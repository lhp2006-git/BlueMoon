package com.bluemoon.apartment.service;

import com.bluemoon.apartment.dto.CreateApartmentOwnershipRequest;
import com.bluemoon.apartment.dto.OwnershipResponse;
import com.bluemoon.apartment.dto.UpdateApartmentOwnershipRequest;
import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ApartmentOwnership;
import com.bluemoon.apartment.mapper.ApartmentMapper;
import com.bluemoon.apartment.repository.ApartmentOwnershipRepository;
import com.bluemoon.apartment.repository.ApartmentRepository;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ApartmentOwnershipService {

    private static final BigDecimal MAX_OWNERSHIP_SHARE = new BigDecimal("100.00");

    private final ApartmentRepository apartmentRepository;
    private final ApartmentOwnershipRepository ownershipRepository;
    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControlService;
    private final ApartmentMapper apartmentMapper;

    public ApartmentOwnershipService(
            ApartmentRepository apartmentRepository,
            ApartmentOwnershipRepository ownershipRepository,
            ResidentRepository residentRepository,
            UserRepository userRepository,
            AccessControlService accessControlService,
            ApartmentMapper apartmentMapper
    ) {
        this.apartmentRepository = apartmentRepository;
        this.ownershipRepository = ownershipRepository;
        this.residentRepository = residentRepository;
        this.userRepository = userRepository;
        this.accessControlService = accessControlService;
        this.apartmentMapper = apartmentMapper;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public PageResponse<OwnershipResponse> listOwnerships(
            Long apartmentId,
            Boolean activeOnly,
            String actorEmail,
            Pageable pageable
    ) {
        User actor = findActor(actorEmail);
        accessControlService.requireApartmentAccess(actor.getUserId(), apartmentId);
        if (!apartmentRepository.existsById(apartmentId)) {
            throw new ResourceNotFoundException("Apartment not found");
        }

        Page<ApartmentOwnership> page = Boolean.TRUE.equals(activeOnly)
                ? ownershipRepository.findByApartmentApartmentIdAndValidToIsNull(apartmentId, pageable)
                : ownershipRepository.findByApartmentApartmentId(apartmentId, pageable);
        return PageResponse.from(page.map(apartmentMapper::toOwnershipResponse));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public OwnershipResponse createOwnership(
            Long apartmentId,
            CreateApartmentOwnershipRequest request,
            String actorEmail
    ) {
        User actor = findActor(actorEmail);
        Apartment apartment = apartmentRepository.findByIdForUpdate(apartmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found"));
        accessControlService.requireBuildingManagerAccess(
                actor.getUserId(),
                apartment.getBuilding().getBuildingId()
        );

        validateShareAndDates(request.ownershipShare(), request.validFrom(), request.validTo());

        Resident resident = residentRepository.findById(request.residentId())
                .orElseThrow(() -> new ResourceNotFoundException("Resident not found"));

        validateNoOverlapAndTotalShare(
                apartmentId,
                resident.getResidentId(),
                request.ownershipShare(),
                request.validFrom(),
                request.validTo(),
                null
        );

        ApartmentOwnership ownership = ApartmentOwnership.create(
                apartment,
                resident,
                request.ownershipShare(),
                request.validFrom(),
                request.validTo()
        );
        return apartmentMapper.toOwnershipResponse(ownershipRepository.save(ownership));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public OwnershipResponse updateOwnership(
            Long apartmentId,
            Long ownershipId,
            UpdateApartmentOwnershipRequest request,
            String actorEmail
    ) {
        User actor = findActor(actorEmail);
        Apartment apartment = apartmentRepository.findByIdForUpdate(apartmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found"));
        accessControlService.requireBuildingManagerAccess(
                actor.getUserId(),
                apartment.getBuilding().getBuildingId()
        );

        ApartmentOwnership ownership = ownershipRepository.findById(ownershipId)
                .orElseThrow(() -> new ResourceNotFoundException("Ownership record not found"));
        if (!ownership.getApartment().getApartmentId().equals(apartmentId)) {
            throw new BadRequestException("Ownership record does not belong to apartment " + apartmentId);
        }

        validateShareAndDates(request.ownershipShare(), request.validFrom(), request.validTo());

        validateNoOverlapAndTotalShare(
                apartmentId,
                ownership.getResident().getResidentId(),
                request.ownershipShare(),
                request.validFrom(),
                request.validTo(),
                ownershipId
        );

        ownership.setOwnershipShare(request.ownershipShare());
        ownership.setValidFrom(request.validFrom());
        ownership.setValidTo(request.validTo());
        return apartmentMapper.toOwnershipResponse(ownershipRepository.save(ownership));
    }

    private void validateShareAndDates(BigDecimal share, LocalDate validFrom, LocalDate validTo) {
        if (share == null || share.compareTo(BigDecimal.ZERO) <= 0 || share.compareTo(MAX_OWNERSHIP_SHARE) > 0) {
            throw new BadRequestException("Ownership share must be greater than 0 and at most 100");
        }
        if (validFrom == null) {
            throw new BadRequestException("Valid-from date is required");
        }
        if (validTo != null && validTo.isBefore(validFrom)) {
            throw new BadRequestException("Valid-to date must not be earlier than valid-from date");
        }
    }

    private void validateNoOverlapAndTotalShare(
            Long apartmentId,
            Long residentId,
            BigDecimal newShare,
            LocalDate validFrom,
            LocalDate validTo,
            Long excludeOwnershipId
    ) {
        List<ApartmentOwnership> existing = ownershipRepository.findByApartmentApartmentId(apartmentId)
                .stream()
                .filter(o -> excludeOwnershipId == null || !excludeOwnershipId.equals(o.getOwnershipId()))
                .filter(o -> rangesOverlap(validFrom, validTo, o.getValidFrom(), o.getValidTo()))
                .toList();

        boolean duplicateResidentOverlap = existing.stream()
                .anyMatch(o -> o.getResident().getResidentId().equals(residentId));
        if (duplicateResidentOverlap) {
            throw new ConflictException("Resident already has an overlapping ownership record for this apartment");
        }

        Set<LocalDate> boundaryDates = new HashSet<>();
        boundaryDates.add(validFrom);
        for (ApartmentOwnership o : existing) {
            if (dateInRange(o.getValidFrom(), validFrom, validTo)) {
                boundaryDates.add(o.getValidFrom());
            }
        }

        for (LocalDate checkDate : boundaryDates) {
            BigDecimal existingSum = existing.stream()
                    .filter(o -> dateInRange(checkDate, o.getValidFrom(), o.getValidTo()))
                    .map(ApartmentOwnership::getOwnershipShare)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal total = existingSum.add(newShare);
            if (total.compareTo(MAX_OWNERSHIP_SHARE) > 0) {
                throw new ConflictException(
                        "Total ownership share for apartment " + apartmentId
                                + " exceeds 100% (calculated: " + total.stripTrailingZeros().toPlainString() + "%)"
                );
            }
        }
    }

    private boolean rangesOverlap(LocalDate start1, LocalDate end1, LocalDate start2, LocalDate end2) {
        boolean firstEndsBeforeSecondStarts = end1 != null && end1.isBefore(start2);
        boolean secondEndsBeforeFirstStarts = end2 != null && end2.isBefore(start1);
        return !firstEndsBeforeSecondStarts && !secondEndsBeforeFirstStarts;
    }

    private boolean dateInRange(LocalDate date, LocalDate start, LocalDate end) {
        return !date.isBefore(start) && (end == null || !date.isAfter(end));
    }

    private User findActor(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }
}
