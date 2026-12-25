package com.bluemoon.apartment.service;

import com.bluemoon.apartment.dto.ApartmentResponse;
import com.bluemoon.apartment.dto.CreateBuildingApartmentRequest;
import com.bluemoon.apartment.dto.UpdateApartmentRequest;
import com.bluemoon.apartment.dto.UpdateApartmentStatusRequest;
import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ApartmentStatus;
import com.bluemoon.apartment.entity.ResidencyStatus;
import com.bluemoon.apartment.mapper.ApartmentMapper;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.apartment.repository.ApartmentResidentRepository;
import com.bluemoon.building.entity.Building;
import com.bluemoon.building.repository.BuildingRepository;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ApartmentService {

    private final ApartmentRepository apartmentRepository;
    private final BuildingRepository buildingRepository;
    private final ApartmentResidentRepository apartmentResidentRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControlService;
    private final ApartmentMapper apartmentMapper;

    public ApartmentService(
            ApartmentRepository apartmentRepository,
            BuildingRepository buildingRepository,
            ApartmentResidentRepository apartmentResidentRepository,
            UserRepository userRepository,
            AccessControlService accessControlService,
            ApartmentMapper apartmentMapper
    ) {
        this.apartmentRepository = apartmentRepository;
        this.buildingRepository = buildingRepository;
        this.apartmentResidentRepository = apartmentResidentRepository;
        this.userRepository = userRepository;
        this.accessControlService = accessControlService;
        this.apartmentMapper = apartmentMapper;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public PageResponse<ApartmentResponse> listApartments(
            Long buildingId,
            String apartmentCode,
            Integer floorNumber,
            ApartmentStatus status,
            String actorEmail,
            Pageable pageable
    ) {
        User actor = findActor(actorEmail);
        String codeFilter = (apartmentCode == null || apartmentCode.isBlank()) ? null : apartmentCode.trim();

        Page<Apartment> page;
        if (accessControlService.isAdmin(actor.getUserId())) {
            if (buildingId != null) {
                findBuilding(buildingId);
            }
            page = apartmentRepository.searchAll(buildingId, codeFilter, floorNumber, status, pageable);
        } else {
            if (buildingId != null) {
                accessControlService.requireBuildingAccess(actor.getUserId(), buildingId);
                findBuilding(buildingId);
                page = apartmentRepository.searchByBuilding(buildingId, codeFilter, floorNumber, status, pageable);
            } else {
                List<Long> accessibleBuildingIds = accessControlService.getAccessibleBuildingIds(actor.getUserId());
                if (accessibleBuildingIds.isEmpty()) {
                    return new PageResponse<>(
                            List.of(), pageable.getPageNumber(), pageable.getPageSize(), 0, 0, true, true
                    );
                }
                page = apartmentRepository.searchByBuildings(
                        accessibleBuildingIds, null, codeFilter, floorNumber, status, pageable
                );
            }
        }

        return mapApartmentPage(page);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public PageResponse<ApartmentResponse> listApartmentsByBuilding(
            Long buildingId,
            String apartmentCode,
            Integer floorNumber,
            ApartmentStatus status,
            String actorEmail,
            Pageable pageable
    ) {
        User actor = findActor(actorEmail);
        accessControlService.requireBuildingAccess(actor.getUserId(), buildingId);
        findBuilding(buildingId);

        String codeFilter = (apartmentCode == null || apartmentCode.isBlank()) ? null : apartmentCode.trim();
        Page<Apartment> page = apartmentRepository
                .searchByBuilding(buildingId, codeFilter, floorNumber, status, pageable);
        return mapApartmentPage(page);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApartmentResponse createApartment(
            Long buildingId,
            CreateBuildingApartmentRequest request,
            String actorEmail
    ) {
        User actor = findActor(actorEmail);
        accessControlService.requireBuildingAccess(actor.getUserId(), buildingId);

        Building building = findBuilding(buildingId);
        String code = request.apartmentCode().trim();
        if (apartmentRepository.existsByBuildingBuildingIdAndApartmentCodeIgnoreCase(buildingId, code)) {
            throw new ConflictException("Apartment code already exists in this building: " + code);
        }

        Apartment apartment = Apartment.create(
                building, code, request.floorNumber(), request.areaM2(), request.bedroomCount()
        );
        return apartmentMapper.toResponse(apartmentRepository.save(apartment), 0L);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApartmentResponse getApartment(Long apartmentId, String actorEmail) {
        User actor = findActor(actorEmail);
        accessControlService.requireApartmentAccess(actor.getUserId(), apartmentId);
        Apartment apartment = findApartment(apartmentId);
        long activeResidents = apartmentResidentRepository
                .countByApartmentApartmentIdAndResidentStatus(apartmentId, ResidencyStatus.ACTIVE);
        return apartmentMapper.toResponse(apartment, activeResidents);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApartmentResponse updateApartment(
            Long apartmentId,
            UpdateApartmentRequest request,
            String actorEmail
    ) {
        User actor = findActor(actorEmail);
        Apartment apartment = findApartment(apartmentId);
        Long buildingId = apartment.getBuilding().getBuildingId();
        accessControlService.requireBuildingAccess(actor.getUserId(), buildingId);

        String newCode = request.apartmentCode().trim();
        if (!apartment.getApartmentCode().equalsIgnoreCase(newCode)
                && apartmentRepository.existsByBuildingBuildingIdAndApartmentCodeIgnoreCase(buildingId, newCode)) {
            throw new ConflictException("Apartment code already exists in this building: " + newCode);
        }

        apartment.setApartmentCode(newCode);
        apartment.setFloorNumber(request.floorNumber());
        apartment.setAreaM2(request.areaM2());
        apartment.setBedroomCount(request.bedroomCount());
        Apartment saved = apartmentRepository.save(apartment);
        long activeResidents = apartmentResidentRepository
                .countByApartmentApartmentIdAndResidentStatus(apartmentId, ResidencyStatus.ACTIVE);
        return apartmentMapper.toResponse(saved, activeResidents);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApartmentResponse updateApartmentStatus(
            Long apartmentId,
            UpdateApartmentStatusRequest request,
            String actorEmail
    ) {
        User actor = findActor(actorEmail);
        Apartment apartment = findApartment(apartmentId);
        accessControlService.requireBuildingAccess(actor.getUserId(), apartment.getBuilding().getBuildingId());

        ApartmentStatus target = request.status();
        long activeResidents = apartmentResidentRepository
                .countByApartmentApartmentIdAndResidentStatus(apartmentId, ResidencyStatus.ACTIVE);

        if (activeResidents > 0 && (target == ApartmentStatus.VACANT
                || target == ApartmentStatus.MAINTENANCE
                || target == ApartmentStatus.INACTIVE)) {
            throw new ConflictException("Cannot change status to " + target + " while active residents exist");
        }

        apartment.setStatus(target);
        return apartmentMapper.toResponse(apartmentRepository.save(apartment), activeResidents);
    }

    private PageResponse<ApartmentResponse> mapApartmentPage(Page<Apartment> page) {
        List<Long> apartmentIds = page.getContent().stream().map(Apartment::getApartmentId).toList();
        Map<Long, Long> activeCountMap = new HashMap<>();
        if (!apartmentIds.isEmpty()) {
            for (ApartmentResidentRepository.ApartmentResidentCountProjection row :
                    apartmentResidentRepository.countByApartmentIdsAndStatus(apartmentIds, ResidencyStatus.ACTIVE)) {
                activeCountMap.put(row.getApartmentId(), row.getActiveCount() != null ? row.getActiveCount() : 0L);
            }
        }
        Page<ApartmentResponse> mapped = page.map(
                a -> apartmentMapper.toResponse(a, activeCountMap.getOrDefault(a.getApartmentId(), 0L))
        );
        return PageResponse.from(mapped);
    }

    private Building findBuilding(Long buildingId) {
        return buildingRepository.findById(buildingId)
                .orElseThrow(() -> new ResourceNotFoundException("Building not found"));
    }

    private Apartment findApartment(Long apartmentId) {
        return apartmentRepository.findById(apartmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found"));
    }

    private User findActor(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }
}
