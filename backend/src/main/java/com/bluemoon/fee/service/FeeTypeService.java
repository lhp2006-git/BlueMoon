package com.bluemoon.fee.service;

import com.bluemoon.building.entity.Building;
import com.bluemoon.building.repository.BuildingRepository;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.fee.dto.CreateFeeTypeRequest;
import com.bluemoon.fee.dto.FeeTypeResponse;
import com.bluemoon.fee.dto.UpdateFeeTypeRequest;
import com.bluemoon.fee.entity.FeeCalculationMethod;
import com.bluemoon.fee.entity.FeeType;
import com.bluemoon.fee.mapper.FeeTypeMapper;
import com.bluemoon.fee.repository.FeeTypeRepository;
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

@Service
public class FeeTypeService {

    private final FeeTypeRepository feeTypeRepository;
    private final BuildingRepository buildingRepository;
    private final ApartmentRepository apartmentRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControlService;
    private final FeeCalculationEngine calculationEngine;
    private final FeeTypeMapper feeTypeMapper;

    public FeeTypeService(
            FeeTypeRepository feeTypeRepository,
            BuildingRepository buildingRepository, ApartmentRepository apartmentRepository,
            UserRepository userRepository,
            AccessControlService accessControlService,
            FeeCalculationEngine calculationEngine,
            FeeTypeMapper feeTypeMapper
    ) {
        this.feeTypeRepository = feeTypeRepository;
        this.buildingRepository = buildingRepository;
        this.apartmentRepository = apartmentRepository;
        this.userRepository = userRepository;
        this.accessControlService = accessControlService;
        this.calculationEngine = calculationEngine;
        this.feeTypeMapper = feeTypeMapper;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public PageResponse<FeeTypeResponse> listFeeTypes(
            Long buildingId,
            boolean includeGlobal,
            FeeCalculationMethod calculationMethod,
            Boolean isActive,
            LocalDate effectiveDate,
            String actorEmail,
            Pageable pageable
    ) {
        if (buildingId != null) {
            User actor = findActor(actorEmail);
            if (accessControlService.isStaff(actor.getUserId())) {
                accessControlService.requireBuildingAccess(actor.getUserId(), buildingId);
            } else {
                accessControlService.requireBuildingVisibility(actor.getUserId(), buildingId);
            }
        }
        Page<FeeType> result;
        if (buildingId != null) {
            result = feeTypeRepository.searchFeeTypes(buildingId, includeGlobal, calculationMethod, isActive, effectiveDate, pageable);
        } else {
            User actor = findActor(actorEmail);
            if (accessControlService.isAdmin(actor.getUserId())) {
                result = feeTypeRepository.searchFeeTypes(null, includeGlobal, calculationMethod, isActive, effectiveDate, pageable);
            } else {
                List<Long> buildings = accessControlService.isStaff(actor.getUserId())
                        ? accessControlService.getAccessibleBuildingIds(actor.getUserId())
                        : accessControlService.getAccessibleApartmentIdsForResident(actor.getUserId()).stream()
                            .map(id -> apartmentRepository.findById(id).map(a -> a.getBuilding().getBuildingId()).orElse(null))
                            .filter(java.util.Objects::nonNull).distinct().toList();
                if (buildings.isEmpty()) buildings = List.of(-1L);
                result = feeTypeRepository.searchFeeTypesForBuildings(buildings, calculationMethod, isActive, effectiveDate, pageable);
            }
        }
        Page<FeeTypeResponse> page = result.map(feeTypeMapper::toResponse);
        return PageResponse.from(page);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public FeeTypeResponse createFeeType(CreateFeeTypeRequest request, String actorEmail) {
        User actor = findActor(actorEmail);
        Building building = resolveAndAuthorizeBuilding(request.buildingId(), actor.getUserId());

        String feeName = normalizeRequiredName(request.feeName());
        validatePriceAndDates(request.unitPrice(), request.effectiveFrom(), request.effectiveTo());
        validateNoOverlappingActivePricing(
                request.buildingId(),
                feeName,
                request.effectiveFrom(),
                request.effectiveTo(),
                null
        );

        FeeType feeType = FeeType.create(
                building,
                feeName,
                normalizeOptional(request.description()),
                request.calculationMethod(),
                calculationEngine.scale(request.unitPrice()),
                request.effectiveFrom(),
                request.effectiveTo()
        );
        return feeTypeMapper.toResponse(feeTypeRepository.save(feeType));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public FeeTypeResponse updateFeeType(Long feeTypeId, UpdateFeeTypeRequest request, String actorEmail) {
        User actor = findActor(actorEmail);
        FeeType feeType = feeTypeRepository.findById(feeTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("Fee type not found"));

        Long buildingId = feeType.getBuilding() != null ? feeType.getBuilding().getBuildingId() : null;
        authorizeFeeTypeMutation(buildingId, actor.getUserId());

        String feeName = normalizeRequiredName(request.feeName());
        validatePriceAndDates(request.unitPrice(), request.effectiveFrom(), request.effectiveTo());

        boolean targetActive = request.isActive() != null ? request.isActive() : Boolean.TRUE.equals(feeType.getIsActive());
        if (targetActive) {
            validateNoOverlappingActivePricing(
                    buildingId,
                    feeName,
                    request.effectiveFrom(),
                    request.effectiveTo(),
                    feeTypeId
            );
        }

        feeType.setFeeName(feeName);
        feeType.setDescription(normalizeOptional(request.description()));
        feeType.setCalculationMethod(request.calculationMethod());
        feeType.setUnitPrice(calculationEngine.scale(request.unitPrice()));
        feeType.setEffectiveFrom(request.effectiveFrom());
        feeType.setEffectiveTo(request.effectiveTo());
        feeType.setIsActive(targetActive);
        return feeTypeMapper.toResponse(feeTypeRepository.save(feeType));
    }

    private Building resolveAndAuthorizeBuilding(Long buildingId, Long actorUserId) {
        authorizeFeeTypeMutation(buildingId, actorUserId);
        if (buildingId == null) {
            return null;
        }
        return buildingRepository.findById(buildingId)
                .orElseThrow(() -> new ResourceNotFoundException("Building not found"));
    }

    private void authorizeFeeTypeMutation(Long buildingId, Long actorUserId) {
        if (buildingId == null) {
            if (!accessControlService.isAdmin(actorUserId)) {
                throw new ForbiddenException("Only ADMIN can manage global fee types");
            }
            return;
        }
        accessControlService.requireBuildingAccess(actorUserId, buildingId);
    }

    private void validatePriceAndDates(BigDecimal unitPrice, LocalDate effectiveFrom, LocalDate effectiveTo) {
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Unit price cannot be negative");
        }
        if (effectiveFrom == null) {
            throw new BadRequestException("Effective-from date is required");
        }
        if (effectiveTo != null && effectiveTo.isBefore(effectiveFrom)) {
            throw new BadRequestException("Effective-to date must not be earlier than effective-from date");
        }
    }

    private void validateNoOverlappingActivePricing(
            Long buildingId,
            String feeName,
            LocalDate effectiveFrom,
            LocalDate effectiveTo,
            Long excludeFeeTypeId
    ) {
        List<FeeType> existing = feeTypeRepository.findActiveByScopeAndName(buildingId, feeName);
        boolean overlaps = existing.stream()
                .filter(f -> excludeFeeTypeId == null || !excludeFeeTypeId.equals(f.getFeeTypeId()))
                .anyMatch(f -> rangesOverlap(effectiveFrom, effectiveTo, f.getEffectiveFrom(), f.getEffectiveTo()));
        if (overlaps) {
            throw new ConflictException("An active fee type with the same name already exists in an overlapping effective period");
        }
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

    private String normalizeRequiredName(String name) {
        if (name == null || name.isBlank()) {
            throw new BadRequestException("Fee name must not be blank");
        }
        return name.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
