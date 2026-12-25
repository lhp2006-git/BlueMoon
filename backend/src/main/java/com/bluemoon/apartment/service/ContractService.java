package com.bluemoon.apartment.service;

import com.bluemoon.apartment.dto.ContractResponse;
import com.bluemoon.apartment.dto.CreateContractRequest;
import com.bluemoon.apartment.dto.UpdateContractRequest;
import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.Contract;
import com.bluemoon.apartment.entity.ContractStatus;
import com.bluemoon.apartment.mapper.ApartmentMapper;
import com.bluemoon.apartment.repository.ApartmentRepository;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ContractService {

    private final ContractRepository contractRepository;
    private final ApartmentRepository apartmentRepository;
    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControlService;
    private final ApartmentMapper apartmentMapper;

    public ContractService(
            ContractRepository contractRepository,
            ApartmentRepository apartmentRepository,
            ResidentRepository residentRepository,
            UserRepository userRepository,
            AccessControlService accessControlService,
            ApartmentMapper apartmentMapper
    ) {
        this.contractRepository = contractRepository;
        this.apartmentRepository = apartmentRepository;
        this.residentRepository = residentRepository;
        this.userRepository = userRepository;
        this.accessControlService = accessControlService;
        this.apartmentMapper = apartmentMapper;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public PageResponse<ContractResponse> listContracts(
            Long apartmentId,
            ContractStatus status,
            Long residentId,
            String actorEmail,
            Pageable pageable
    ) {
        User actor = findActor(actorEmail);
        if (apartmentId != null) {
            accessControlService.requireApartmentAccess(actor.getUserId(), apartmentId);
        }

        Page<Contract> page;
        if (accessControlService.isAdmin(actor.getUserId())) {
            page = contractRepository.searchContracts(apartmentId, status, residentId, pageable);
        } else if (accessControlService.isStaff(actor.getUserId())) {
            List<Long> buildingIds = accessControlService.getAccessibleBuildingIds(actor.getUserId());
            if (buildingIds.isEmpty()) {
                return PageResponse.from(Page.empty(pageable));
            }
            page = contractRepository.searchContractsByBuildings(buildingIds, apartmentId, status, residentId, pageable);
        } else {
            Optional<Resident> residentOpt = residentRepository.findByUserUserId(actor.getUserId());
            if (residentOpt.isEmpty()) {
                return PageResponse.from(Page.empty(pageable));
            }
            if (apartmentId != null) {
                page = contractRepository.searchContractsForResident(
                        residentOpt.get().getResidentId(), apartmentId, status, pageable);
            } else {
                page = contractRepository.searchContractsForResident(
                        residentOpt.get().getResidentId(), null, status, pageable
                );
            }
        }

        return PageResponse.from(page.map(apartmentMapper::toContractResponse));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ContractResponse getContract(Long contractId, String actorEmail) {
        User actor = findActor(actorEmail);
        Contract contract = findContract(contractId);
        accessControlService.requireApartmentAccess(actor.getUserId(), contract.getApartment().getApartmentId());
        if (!accessControlService.isStaff(actor.getUserId())) {
            Resident resident = residentRepository.findByUserUserId(actor.getUserId())
                    .orElseThrow(() -> new com.bluemoon.common.exception.ForbiddenException("Resident profile required"));
            if (!contract.getLessorResident().getResidentId().equals(resident.getResidentId())
                    && !contract.getTenantResident().getResidentId().equals(resident.getResidentId())) {
                throw new com.bluemoon.common.exception.ForbiddenException("Contract access denied");
            }
        }
        return apartmentMapper.toContractResponse(contract);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ContractResponse createContract(CreateContractRequest request, String actorEmail) {
        User actor = findActor(actorEmail);
        Apartment apartment = apartmentRepository.findByIdForUpdate(request.apartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found"));
        accessControlService.requireBuildingManagerAccess(
                actor.getUserId(),
                apartment.getBuilding().getBuildingId()
        );

        if (request.lessorResidentId().equals(request.tenantResidentId())) {
            throw new BadRequestException("Lessor and tenant must be different residents");
        }
        validateDatesAndAmounts(request.startDate(), request.endDate(), request.monthlyRent(), request.depositAmount());

        String contractNumber = request.contractNumber().trim();
        if (contractNumber.isEmpty()) {
            throw new BadRequestException("Contract number must not be blank");
        }
        if (contractRepository.existsByContractNumber(contractNumber)) {
            throw new ConflictException("Contract number already exists: " + contractNumber);
        }

        Resident lessor = residentRepository.findById(request.lessorResidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Lessor resident not found"));
        Resident tenant = residentRepository.findById(request.tenantResidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Tenant resident not found"));

        ContractStatus status = request.contractStatus() != null ? request.contractStatus() : ContractStatus.DRAFT;
        if (status == ContractStatus.ACTIVE) {
            validateNoOverlappingActiveContract(apartment.getApartmentId(), request.startDate(), request.endDate(), null);
        }

        Contract contract = Contract.create(
                apartment,
                lessor,
                tenant,
                contractNumber,
                request.startDate(),
                request.endDate(),
                request.monthlyRent(),
                request.depositAmount() != null ? request.depositAmount() : BigDecimal.ZERO,
                status,
                normalizeNotes(request.notes())
        );
        return apartmentMapper.toContractResponse(contractRepository.save(contract));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ContractResponse updateContract(Long contractId, UpdateContractRequest request, String actorEmail) {
        User actor = findActor(actorEmail);
        Contract contract = findContract(contractId);
        Apartment apartment = apartmentRepository.findByIdForUpdate(contract.getApartment().getApartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found"));
        accessControlService.requireBuildingManagerAccess(
                actor.getUserId(),
                apartment.getBuilding().getBuildingId()
        );

        validateDatesAndAmounts(request.startDate(), request.endDate(), request.monthlyRent(), request.depositAmount());
        validateStatusTransition(contract.getContractStatus(), request.contractStatus());

        if (request.contractStatus() == ContractStatus.ACTIVE) {
            validateNoOverlappingActiveContract(
                    apartment.getApartmentId(),
                    request.startDate(),
                    request.endDate(),
                    contractId
            );
        }

        contract.setStartDate(request.startDate());
        contract.setEndDate(request.endDate());
        contract.setMonthlyRent(request.monthlyRent());
        contract.setDepositAmount(request.depositAmount() != null ? request.depositAmount() : BigDecimal.ZERO);
        contract.setContractStatus(request.contractStatus());
        contract.setNotes(normalizeNotes(request.notes()));
        return apartmentMapper.toContractResponse(contractRepository.save(contract));
    }

    private void validateDatesAndAmounts(
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal monthlyRent,
            BigDecimal depositAmount
    ) {
        if (startDate == null || endDate == null) {
            throw new BadRequestException("Start date and end date are required");
        }
        if (endDate.isBefore(startDate)) {
            throw new BadRequestException("Contract end date must not be earlier than start date");
        }
        if (monthlyRent == null || monthlyRent.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Monthly rent cannot be negative");
        }
        if (depositAmount != null && depositAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Deposit amount cannot be negative");
        }
    }

    private void validateStatusTransition(ContractStatus current, ContractStatus target) {
        if (target == null) throw new BadRequestException("Contract status is required");
        if (current == target) {
            return;
        }
        if (current == ContractStatus.TERMINATED || current == ContractStatus.EXPIRED) {
            throw new ConflictException("Cannot change status of a " + current + " contract to " + target);
        }
        if (current == ContractStatus.ACTIVE && target == ContractStatus.DRAFT) {
            throw new ConflictException("An active contract cannot return to draft");
        }
    }

    private void validateNoOverlappingActiveContract(
            Long apartmentId,
            LocalDate startDate,
            LocalDate endDate,
            Long excludeContractId
    ) {
        List<Contract> activeContracts = contractRepository
                .findByApartmentApartmentIdAndContractStatus(apartmentId, ContractStatus.ACTIVE);
        boolean overlaps = activeContracts.stream()
                .filter(c -> excludeContractId == null || !excludeContractId.equals(c.getContractId()))
                .anyMatch(c -> !endDate.isBefore(c.getStartDate()) && !c.getEndDate().isBefore(startDate));
        if (overlaps) {
            throw new ConflictException("Apartment already has an overlapping ACTIVE lease contract");
        }
    }

    private Contract findContract(Long contractId) {
        return contractRepository.findById(contractId)
                .orElseThrow(() -> new ResourceNotFoundException("Contract not found"));
    }

    private User findActor(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private String normalizeNotes(String notes) {
        if (notes == null || notes.isBlank()) {
            return null;
        }
        return notes.trim();
    }
}
