package com.bluemoon.apartment.service;

import com.bluemoon.apartment.dto.ApartmentResidentResponse;
import com.bluemoon.apartment.dto.CreateApartmentResidentRequest;
import com.bluemoon.apartment.dto.MoveOutResidentRequest;
import com.bluemoon.apartment.dto.UpdateApartmentResidentRequest;
import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ApartmentResident;
import com.bluemoon.apartment.entity.ApartmentStatus;
import com.bluemoon.apartment.entity.Contract;
import com.bluemoon.apartment.entity.ContractStatus;
import com.bluemoon.apartment.entity.RelationType;
import com.bluemoon.apartment.entity.ResidencyStatus;
import com.bluemoon.apartment.mapper.ApartmentMapper;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.apartment.repository.ApartmentResidentRepository;
import com.bluemoon.apartment.repository.ContractRepository;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.resident.entity.Resident;
import com.bluemoon.resident.repository.ResidentRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ApartmentResidentService {

    private final ApartmentRepository apartmentRepository;
    private final ApartmentResidentRepository apartmentResidentRepository;
    private final ResidentRepository residentRepository;
    private final ContractRepository contractRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControlService;
    private final ApartmentMapper apartmentMapper;

    public ApartmentResidentService(
            ApartmentRepository apartmentRepository,
            ApartmentResidentRepository apartmentResidentRepository,
            ResidentRepository residentRepository,
            ContractRepository contractRepository,
            UserRepository userRepository,
            AccessControlService accessControlService,
            ApartmentMapper apartmentMapper
    ) {
        this.apartmentRepository = apartmentRepository;
        this.apartmentResidentRepository = apartmentResidentRepository;
        this.residentRepository = residentRepository;
        this.contractRepository = contractRepository;
        this.userRepository = userRepository;
        this.accessControlService = accessControlService;
        this.apartmentMapper = apartmentMapper;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public PageResponse<ApartmentResidentResponse> listApartmentResidents(
            Long apartmentId,
            ResidencyStatus status,
            RelationType relationType,
            String actorEmail,
            Pageable pageable
    ) {
        User actor = findActor(actorEmail);
        accessControlService.requireApartmentAccess(actor.getUserId(), apartmentId);
        if (!apartmentRepository.existsById(apartmentId)) {
            throw new ResourceNotFoundException("Apartment not found");
        }

        Page<ApartmentResidentResponse> page = apartmentResidentRepository
                .searchByApartment(apartmentId, status, relationType, pageable)
                .map(apartmentMapper::toApartmentResidentResponse);
        return PageResponse.from(page);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApartmentResidentResponse addApartmentResident(
            Long apartmentId,
            CreateApartmentResidentRequest request,
            String actorEmail
    ) {
        User actor = findActor(actorEmail);
        Apartment apartment = apartmentRepository.findByIdForUpdate(apartmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found"));
        accessControlService.requireBuildingManagerAccess(
                actor.getUserId(),
                apartment.getBuilding().getBuildingId()
        );

        ResidencyStatus status = request.residentStatus() != null
                ? request.residentStatus()
                : (request.moveOutDate() == null ? ResidencyStatus.ACTIVE : ResidencyStatus.MOVED_OUT);

        validateDatesAndStatus(request.moveInDate(), request.moveOutDate(), status);

        Resident resident = residentRepository.findById(request.residentId())
                .orElseThrow(() -> new ResourceNotFoundException("Resident not found"));

        validateNoOverlappingResidency(
                resident.getResidentId(),
                request.moveInDate(),
                request.moveOutDate(),
                null
        );

        Contract contract = resolveAndValidateContract(
                request.contractId(),
                apartmentId,
                resident.getResidentId(),
                request.relationType(),
                request.moveInDate(),
                request.moveOutDate(),
                status
        );

        ApartmentResident entity = ApartmentResident.create(
                apartment,
                resident,
                contract,
                request.relationType(),
                request.moveInDate(),
                request.moveOutDate(),
                status
        );
        ApartmentResident saved = apartmentResidentRepository.save(entity);

        if (status == ResidencyStatus.ACTIVE && apartment.getStatus() == ApartmentStatus.VACANT) {
            apartment.setStatus(ApartmentStatus.OCCUPIED);
            apartmentRepository.save(apartment);
        }

        return apartmentMapper.toApartmentResidentResponse(saved);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApartmentResidentResponse updateApartmentResident(
            Long apartmentId,
            Long apartmentResidentId,
            UpdateApartmentResidentRequest request,
            String actorEmail
    ) {
        User actor = findActor(actorEmail);
        Apartment apartment = apartmentRepository.findByIdForUpdate(apartmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found"));
        accessControlService.requireBuildingManagerAccess(
                actor.getUserId(),
                apartment.getBuilding().getBuildingId()
        );

        ApartmentResident entity = apartmentResidentRepository.findById(apartmentResidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Apartment residency record not found"));
        if (!entity.getApartment().getApartmentId().equals(apartmentId)) {
            throw new BadRequestException("Residency record does not belong to apartment " + apartmentId);
        }

        validateDatesAndStatus(request.moveInDate(), request.moveOutDate(), request.residentStatus());

        validateNoOverlappingResidency(
                entity.getResident().getResidentId(),
                request.moveInDate(),
                request.moveOutDate(),
                apartmentResidentId
        );

        Contract contract = resolveAndValidateContract(
                request.contractId(),
                apartmentId,
                entity.getResident().getResidentId(),
                request.relationType(),
                request.moveInDate(),
                request.moveOutDate(),
                request.residentStatus()
        );

        entity.setContract(contract);
        entity.setRelationType(request.relationType());
        entity.setMoveInDate(request.moveInDate());
        entity.setMoveOutDate(request.moveOutDate());
        entity.setResidentStatus(request.residentStatus());
        ApartmentResident saved = apartmentResidentRepository.save(entity);

        syncApartmentOccupancyStatus(apartment);
        return apartmentMapper.toApartmentResidentResponse(saved);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApartmentResidentResponse moveOutResident(
            Long apartmentId,
            Long apartmentResidentId,
            MoveOutResidentRequest request,
            String actorEmail
    ) {
        User actor = findActor(actorEmail);
        Apartment apartment = apartmentRepository.findByIdForUpdate(apartmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found"));
        accessControlService.requireBuildingManagerAccess(
                actor.getUserId(),
                apartment.getBuilding().getBuildingId()
        );

        ApartmentResident entity = apartmentResidentRepository.findById(apartmentResidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Apartment residency record not found"));
        if (!entity.getApartment().getApartmentId().equals(apartmentId)) {
            throw new BadRequestException("Residency record does not belong to apartment " + apartmentId);
        }
        if (entity.getResidentStatus() == ResidencyStatus.MOVED_OUT) {
            throw new ConflictException("Resident has already moved out of this apartment");
        }

        LocalDate moveOutDate = request.moveOutDate();
        validateDatesAndStatus(entity.getMoveInDate(), moveOutDate, ResidencyStatus.MOVED_OUT);
        if (entity.getContract() != null && moveOutDate.isAfter(entity.getContract().getEndDate())) {
            throw new BadRequestException("Move-out date cannot be after linked contract end date");
        }

        entity.setMoveOutDate(moveOutDate);
        entity.setResidentStatus(ResidencyStatus.MOVED_OUT);
        ApartmentResident saved = apartmentResidentRepository.save(entity);

        syncApartmentOccupancyStatus(apartment);
        return apartmentMapper.toApartmentResidentResponse(saved);
    }

    private void syncApartmentOccupancyStatus(Apartment apartment) {
        long activeCount = apartmentResidentRepository
                .countByApartmentApartmentIdAndResidentStatus(apartment.getApartmentId(), ResidencyStatus.ACTIVE);
        if (activeCount > 0 && apartment.getStatus() == ApartmentStatus.VACANT) {
            apartment.setStatus(ApartmentStatus.OCCUPIED);
            apartmentRepository.save(apartment);
        } else if (activeCount == 0 && apartment.getStatus() == ApartmentStatus.OCCUPIED) {
            apartment.setStatus(ApartmentStatus.VACANT);
            apartmentRepository.save(apartment);
        }
    }

    private void validateDatesAndStatus(LocalDate moveInDate, LocalDate moveOutDate, ResidencyStatus status) {
        if (moveInDate == null) {
            throw new BadRequestException("Move-in date is required");
        }
        if (moveOutDate != null && moveOutDate.isBefore(moveInDate)) {
            throw new BadRequestException("Move-out date must not be earlier than move-in date");
        }
        if (status == ResidencyStatus.ACTIVE && moveOutDate != null) {
            throw new BadRequestException("ACTIVE residency must not have a move-out date");
        }
        if (status == ResidencyStatus.MOVED_OUT && moveOutDate == null) {
            throw new BadRequestException("MOVED_OUT residency must specify a move-out date");
        }
    }

    private void validateNoOverlappingResidency(
            Long residentId,
            LocalDate moveInDate,
            LocalDate moveOutDate,
            Long excludeId
    ) {
        List<ApartmentResident> existing = apartmentResidentRepository.findByResidentResidentId(residentId);
        boolean overlaps = existing.stream()
                .filter(ar -> excludeId == null || !excludeId.equals(ar.getApartmentResidentId()))
                .anyMatch(ar -> rangesOverlap(moveInDate, moveOutDate, ar.getMoveInDate(), ar.getMoveOutDate()));
        if (overlaps) {
            throw new ConflictException("Resident already has an overlapping residency period");
        }
    }

    private Contract resolveAndValidateContract(
            Long contractId,
            Long apartmentId,
            Long residentId,
            RelationType relationType,
            LocalDate moveInDate,
            LocalDate moveOutDate,
            ResidencyStatus status
    ) {
        if (contractId == null) {
            return null;
        }
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new ResourceNotFoundException("Contract not found"));

        if (!contract.getApartment().getApartmentId().equals(apartmentId)) {
            throw new BadRequestException("Linked contract does not belong to apartment " + apartmentId);
        }
        if (relationType == RelationType.TENANT
                && !contract.getTenantResident().getResidentId().equals(residentId)) {
            throw new BadRequestException("TENANT resident must match the tenant of the linked contract");
        }
        if (relationType == RelationType.OWNER
                && !contract.getLessorResident().getResidentId().equals(residentId)) {
            throw new BadRequestException("OWNER resident must match the lessor of the linked contract");
        }
        if (status == ResidencyStatus.ACTIVE && contract.getContractStatus() != ContractStatus.ACTIVE) {
            throw new BadRequestException("Active residency can only be linked to an ACTIVE contract");
        }
        if (moveInDate.isBefore(contract.getStartDate()) || moveInDate.isAfter(contract.getEndDate())) {
            throw new BadRequestException("Move-in date must fall within the linked contract period");
        }
        if (moveOutDate != null && moveOutDate.isAfter(contract.getEndDate())) {
            throw new BadRequestException("Move-out date cannot be after the linked contract end date");
        }
        return contract;
    }

    private boolean rangesOverlap(LocalDate start1, LocalDate end1, LocalDate start2, LocalDate end2) {
        boolean firstEndsBeforeSecondStarts = end1 != null && end1.isBefore(start2);
        boolean secondEndsBeforeFirstStarts = end2 != null && end2.isBefore(start1);
        return !firstEndsBeforeSecondStarts && !secondEndsBeforeFirstStarts;
    }

    private User findActor(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }
}
