package com.bluemoon.facility.service;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.building.repository.BuildingUserRoleRepository;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.facility.dto.CreateFacilityBookingRequest;
import com.bluemoon.facility.dto.FacilityBookingResponse;
import com.bluemoon.facility.entity.BookingStatus;
import com.bluemoon.facility.entity.Facility;
import com.bluemoon.facility.entity.FacilityBooking;
import com.bluemoon.facility.entity.FacilityStatus;
import com.bluemoon.facility.mapper.FacilityMapper;
import com.bluemoon.facility.repository.FacilityBookingRepository;
import com.bluemoon.facility.repository.FacilityRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class FacilityBookingService {

    private static final List<BookingStatus> BLOCKING_STATUSES = List.of(
            BookingStatus.PENDING,
            BookingStatus.APPROVED
    );

    private final FacilityBookingRepository facilityBookingRepository;
    private final FacilityRepository facilityRepository;
    private final ApartmentRepository apartmentRepository;
    private final UserRepository userRepository;
    private final BuildingUserRoleRepository buildingUserRoleRepository;
    private final AccessControlService accessControlService;
    private final FacilityMapper facilityMapper;

    public FacilityBookingService(
            FacilityBookingRepository facilityBookingRepository,
            FacilityRepository facilityRepository,
            ApartmentRepository apartmentRepository,
            UserRepository userRepository,
            BuildingUserRoleRepository buildingUserRoleRepository,
            AccessControlService accessControlService,
            FacilityMapper facilityMapper
    ) {
        this.facilityBookingRepository = facilityBookingRepository;
        this.facilityRepository = facilityRepository;
        this.apartmentRepository = apartmentRepository;
        this.userRepository = userRepository;
        this.buildingUserRoleRepository = buildingUserRoleRepository;
        this.accessControlService = accessControlService;
        this.facilityMapper = facilityMapper;
    }

    @Transactional
    public FacilityBookingResponse createBooking(String actorEmail, CreateFacilityBookingRequest request) {
        User actor = getUserByEmail(actorEmail);

        if (!request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("endTime must be after startTime");
        }
        if (request.startTime().isBefore(Instant.now())) {
            throw new BadRequestException("startTime cannot be in the past");
        }

        // Lock facility row to prevent concurrent double-booking for overlapping intervals
        Facility facility = facilityRepository.findByIdForUpdate(request.facilityId())
                .orElseThrow(() -> new ResourceNotFoundException("Facility not found"));

        if (facility.getStatus() != FacilityStatus.ACTIVE) {
            throw new BadRequestException("Facility is not active for booking");
        }

        if (request.attendeeCount() > facility.getCapacity()) {
            throw new BadRequestException("attendeeCount exceeds facility capacity (" + facility.getCapacity() + ")");
        }

        Apartment apartment = apartmentRepository.findById(request.apartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found"));

        accessControlService.requireApartmentAccess(actor.getUserId(), apartment.getApartmentId());

        if (facility.getBuilding() != null
                && !facility.getBuilding().getBuildingId().equals(apartment.getBuilding().getBuildingId())) {
            throw new ForbiddenException("Apartment does not belong to the facility's building");
        }

        boolean overlap = facilityBookingRepository.existsOverlappingBooking(
                facility.getFacilityId(),
                request.startTime(),
                request.endTime(),
                BLOCKING_STATUSES
        );
        if (overlap) {
            throw new ConflictException("Selected time slot overlaps with an existing booking");
        }

        BookingStatus initialStatus = facility.isBookingRequired()
                ? BookingStatus.PENDING
                : BookingStatus.APPROVED;

        FacilityBooking booking = FacilityBooking.create(
                facility,
                apartment,
                actor,
                request.startTime(),
                request.endTime(),
                request.attendeeCount(),
                request.purpose(),
                initialStatus
        );

        return facilityMapper.toBookingResponse(facilityBookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public PageResponse<FacilityBookingResponse> listMyBookings(String actorEmail, Pageable pageable) {
        User actor = getUserByEmail(actorEmail);
        Page<FacilityBookingResponse> page = facilityBookingRepository
                .findByBookedByUserUserId(actor.getUserId(), pageable)
                .map(facilityMapper::toBookingResponse);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public PageResponse<FacilityBookingResponse> listBookings(
            String actorEmail,
            Long facilityId,
            BookingStatus status,
            Pageable pageable
    ) {
        User actor = getUserByEmail(actorEmail);
        if (accessControlService.isAdmin(actor.getUserId())) {
            return PageResponse.from(
                    facilityBookingRepository.searchAll(facilityId, status, pageable)
                            .map(facilityMapper::toBookingResponse)
            );
        }

        List<Long> buildingIds = buildingUserRoleRepository.findByIdUserId(actor.getUserId())
                .stream()
                .map(bur -> bur.getBuilding().getBuildingId())
                .distinct()
                .toList();

        if (buildingIds.isEmpty()) {
            throw new ForbiddenException("No building access assigned");
        }

        return PageResponse.from(
                facilityBookingRepository.searchForBuildings(buildingIds, facilityId, status, pageable)
                        .map(facilityMapper::toBookingResponse)
        );
    }

    @Transactional
    public FacilityBookingResponse cancelBooking(String actorEmail, Long bookingId) {
        User actor = getUserByEmail(actorEmail);
        FacilityBooking booking = facilityBookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        boolean isOwner = booking.getBookedByUser().getUserId().equals(actor.getUserId());
        if (!isOwner) {
            authorizeFacilityManagement(actor.getUserId(), booking.getFacility());
        }

        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.APPROVED) {
            throw new BadRequestException("Only PENDING or APPROVED bookings can be cancelled");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        return facilityMapper.toBookingResponse(facilityBookingRepository.save(booking));
    }

    @Transactional
    public FacilityBookingResponse approveBooking(String actorEmail, Long bookingId) {
        User actor = getUserByEmail(actorEmail);
        FacilityBooking booking = facilityBookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        authorizeFacilityManagement(actor.getUserId(), booking.getFacility());

        // Serialize approvals with new bookings and other approvals for this facility.
        Facility facility = facilityRepository.findByIdForUpdate(booking.getFacility().getFacilityId())
                .orElseThrow(() -> new ResourceNotFoundException("Facility not found"));

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BadRequestException("Only PENDING bookings can be approved");
        }

        boolean overlap = facilityBookingRepository.existsOverlappingBookingExcluding(
                facility.getFacilityId(),
                booking.getBookingId(),
                booking.getStartTime(),
                booking.getEndTime(),
                List.of(BookingStatus.APPROVED)
        );
        if (overlap) {
            throw new ConflictException("Cannot approve: time slot overlaps with an already approved booking");
        }

        booking.setStatus(BookingStatus.APPROVED);
        booking.setApprovedByUser(actor);
        booking.setApprovedAt(Instant.now());
        return facilityMapper.toBookingResponse(facilityBookingRepository.save(booking));
    }

    @Transactional
    public FacilityBookingResponse rejectBooking(String actorEmail, Long bookingId) {
        User actor = getUserByEmail(actorEmail);
        FacilityBooking booking = facilityBookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        authorizeFacilityManagement(actor.getUserId(), booking.getFacility());

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BadRequestException("Only PENDING bookings can be rejected");
        }

        booking.setStatus(BookingStatus.REJECTED);
        booking.setApprovedByUser(actor);
        booking.setApprovedAt(Instant.now());
        return facilityMapper.toBookingResponse(facilityBookingRepository.save(booking));
    }

    private void authorizeFacilityManagement(Long userId, Facility facility) {
        if (facility.getBuilding() != null) {
            accessControlService.requireBuildingAccess(userId, facility.getBuilding().getBuildingId());
        } else if (!accessControlService.isAdmin(userId)) {
            throw new ForbiddenException("Only ADMIN can manage bookings for complex-wide facilities");
        }
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
