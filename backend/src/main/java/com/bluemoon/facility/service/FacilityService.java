package com.bluemoon.facility.service;

import com.bluemoon.building.entity.Building;
import com.bluemoon.building.repository.BuildingRepository;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.facility.dto.CreateFacilityRequest;
import com.bluemoon.facility.dto.FacilityAvailabilitySlotResponse;
import com.bluemoon.facility.dto.FacilityResponse;
import com.bluemoon.facility.dto.UpdateFacilityRequest;
import com.bluemoon.facility.entity.BookingStatus;
import com.bluemoon.facility.entity.Facility;
import com.bluemoon.facility.entity.FacilityStatus;
import com.bluemoon.facility.mapper.FacilityMapper;
import com.bluemoon.facility.repository.FacilityBookingRepository;
import com.bluemoon.facility.repository.FacilityRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class FacilityService {

    private static final List<BookingStatus> BLOCKING_STATUSES = List.of(
            BookingStatus.PENDING,
            BookingStatus.APPROVED
    );

    private final FacilityRepository facilityRepository;
    private final FacilityBookingRepository facilityBookingRepository;
    private final BuildingRepository buildingRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControlService;
    private final FacilityMapper facilityMapper;

    public FacilityService(
            FacilityRepository facilityRepository,
            FacilityBookingRepository facilityBookingRepository,
            BuildingRepository buildingRepository,
            UserRepository userRepository,
            AccessControlService accessControlService,
            FacilityMapper facilityMapper
    ) {
        this.facilityRepository = facilityRepository;
        this.facilityBookingRepository = facilityBookingRepository;
        this.buildingRepository = buildingRepository;
        this.userRepository = userRepository;
        this.accessControlService = accessControlService;
        this.facilityMapper = facilityMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<FacilityResponse> listFacilities(Long buildingId, FacilityStatus status, Pageable pageable) {
        Specification<Facility> spec = Specification.where(null);
        if (buildingId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("building").get("buildingId"), buildingId));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        Page<FacilityResponse> page = facilityRepository.findAll(spec, pageable)
                .map(facilityMapper::toResponse);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public FacilityResponse getFacility(Long facilityId) {
        Facility facility = facilityRepository.findById(facilityId)
                .orElseThrow(() -> new ResourceNotFoundException("Facility not found"));
        return facilityMapper.toResponse(facility);
    }

    @Transactional
    public FacilityResponse createFacility(String actorEmail, CreateFacilityRequest request) {
        User actor = getUserByEmail(actorEmail);
        Building building = resolveAndAuthorizeBuilding(actor.getUserId(), request.buildingId());
        boolean bookingRequired = request.bookingRequired() == null || request.bookingRequired();

        Facility facility = Facility.create(
                building,
                request.name().trim(),
                request.description(),
                request.location(),
                request.capacity(),
                bookingRequired
        );
        return facilityMapper.toResponse(facilityRepository.save(facility));
    }

    @Transactional
    public FacilityResponse updateFacility(String actorEmail, Long facilityId, UpdateFacilityRequest request) {
        User actor = getUserByEmail(actorEmail);
        Facility facility = facilityRepository.findById(facilityId)
                .orElseThrow(() -> new ResourceNotFoundException("Facility not found"));

        if (facility.getBuilding() != null) {
            accessControlService.requireBuildingAccess(actor.getUserId(), facility.getBuilding().getBuildingId());
        } else if (!accessControlService.isAdmin(actor.getUserId())) {
            throw new ForbiddenException("Only ADMIN can modify complex-wide facilities");
        }

        Building targetBuilding = resolveAndAuthorizeBuilding(actor.getUserId(), request.buildingId());
        facility.setBuilding(targetBuilding);
        facility.setName(request.name().trim());
        facility.setDescription(request.description());
        facility.setLocation(request.location());
        facility.setCapacity(request.capacity());
        facility.setBookingRequired(request.bookingRequired());
        facility.setStatus(request.status());

        return facilityMapper.toResponse(facilityRepository.save(facility));
    }

    @Transactional(readOnly = true)
    public List<FacilityAvailabilitySlotResponse> getAvailability(Long facilityId, Instant from, Instant to) {
        if (!facilityRepository.existsById(facilityId)) {
            throw new ResourceNotFoundException("Facility not found");
        }
        if (from == null || to == null || !to.isAfter(from)) {
            throw new BadRequestException("Invalid availability time range: 'to' must be after 'from'");
        }
        return facilityBookingRepository.findActiveSlotsInRange(facilityId, from, to, BLOCKING_STATUSES)
                .stream()
                .map(facilityMapper::toAvailabilitySlot)
                .toList();
    }

    private Building resolveAndAuthorizeBuilding(Long userId, Long buildingId) {
        if (buildingId == null) {
            if (!accessControlService.isAdmin(userId)) {
                throw new ForbiddenException("Only ADMIN can manage complex-wide facilities");
            }
            return null;
        }
        accessControlService.requireBuildingAccess(userId, buildingId);
        return buildingRepository.findById(buildingId)
                .orElseThrow(() -> new ResourceNotFoundException("Building not found"));
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
