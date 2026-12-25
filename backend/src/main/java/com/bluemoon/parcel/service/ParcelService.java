package com.bluemoon.parcel.service;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.building.repository.BuildingUserRoleRepository;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.*;
import com.bluemoon.parcel.dto.*;
import com.bluemoon.parcel.entity.*;
import com.bluemoon.parcel.repository.*;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.repository.UserRepository;
import com.bluemoon.user.repository.UserRoleRepository;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

@Service
public class ParcelService {
    private final ParcelRepository parcels;
    private final ParcelEventRepository events;
    private final ApartmentRepository apartments;
    private final UserRepository users;
    private final UserRoleRepository roles;
    private final BuildingUserRoleRepository assignments;
    private final AccessControlService access;

    public ParcelService(ParcelRepository parcels, ParcelEventRepository events, ApartmentRepository apartments,
                         UserRepository users, UserRoleRepository roles, BuildingUserRoleRepository assignments,
                         AccessControlService access) {
        this.parcels = parcels;
        this.events = events;
        this.apartments = apartments;
        this.users = users;
        this.roles = roles;
        this.assignments = assignments;
        this.access = access;
    }

    private Long actor(String email) {
        return users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found")).getUserId();
    }

    // Even administrators must have an explicit building assignment to perform writes.
    private void requireAssigned(Long userId, Long buildingId) {
        for (String role : List.of("MANAGER", "ACCOUNTANT")) {
            if (roles.existsByIdUserIdAndRoleRoleCode(userId, role)
                    && assignments.existsByIdBuildingIdAndIdUserIdAndRoleRoleCode(buildingId, userId, role)) return;
        }
        throw new ForbiddenException("Building assignment required");
    }

    private List<Long> staffBuildings(Long userId) {
        Set<Long> ids = new LinkedHashSet<>();
        for (var assignment : assignments.findByIdUserId(userId)) {
            String role = assignment.getRole().getRoleCode();
            if ((role.equals("MANAGER") || role.equals("ACCOUNTANT"))
                    && roles.existsByIdUserIdAndRoleRoleCode(userId, role)) {
                ids.add(assignment.getId().getBuildingId());
            }
        }
        return List.copyOf(ids);
    }

    private List<Long> residentApartments(Long userId) {
        return roles.existsByIdUserIdAndRoleRoleCode(userId, "RESIDENT")
                ? parcels.currentApartmentIds(userId) : List.of();
    }

    private void requireRead(Long userId, Parcel parcel) {
        if (access.isAdmin(userId)) return;
        Apartment apartment = parcel.getApartment();
        if (staffBuildings(userId).contains(apartment.getBuilding().getBuildingId())
                || residentApartments(userId).contains(apartment.getApartmentId())) return;
        throw new ForbiddenException("Parcel access denied");
    }

    @Transactional
    public ParcelResponse create(CreateParcelRequest request, String email) {
        Long userId = actor(email);
        Apartment apartment = apartments.findById(request.apartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found"));
        requireAssigned(userId, apartment.getBuilding().getBuildingId());
        if (request.recipientResidentId() != null
                && !parcels.isCurrentRecipient(request.apartmentId(), request.recipientResidentId())) {
            throw new BadRequestException("Recipient does not currently belong to the apartment");
        }
        String carrier = clean(request.carrier());
        String tracking = clean(request.trackingCode());
        if (tracking != null && carrier == null) throw new BadRequestException("Carrier is required with tracking code");
        if (tracking != null) tracking = tracking.toUpperCase(Locale.ROOT);
        if (tracking != null && tracking.length() > 100) throw new BadRequestException("Tracking code is too long");
        Instant now = Instant.now();
        Parcel parcel = parcels.saveAndFlush(new Parcel(apartment, request.recipientResidentId(), carrier, tracking, userId, now));
        events.save(new ParcelEvent(parcel.getId(), "RECEIVED", userId, now, null));
        return response(parcel, true, true);
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @Transactional(readOnly = true)
    public PageResponse<ParcelResponse> list(Long apartmentId, String apartmentCode, String trackingCode,
                                              ParcelStatus status, boolean myOnly, String email, Pageable pageable) {
        Long userId = actor(email);
        boolean admin = !myOnly && access.isAdmin(userId);
        List<Long> buildings = myOnly ? List.of() : staffBuildings(userId);
        List<Long> residentIds = residentApartments(userId);
        if (myOnly) buildings = List.of();
        final List<Long> buildingScope = buildings;
        Specification<Parcel> spec = (root, query, cb) -> {
            var apartment = root.join("apartment");
            var scope = admin ? cb.conjunction() : cb.or(
                    buildingScope.isEmpty() ? cb.disjunction() : apartment.get("building").get("buildingId").in(buildingScope),
                    residentIds.isEmpty() ? cb.disjunction() : apartment.get("apartmentId").in(residentIds));
            var predicate = scope;
            if (apartmentId != null) predicate = cb.and(predicate, cb.equal(apartment.get("apartmentId"), apartmentId));
            if (status != null) predicate = cb.and(predicate, cb.equal(root.get("status"), status));
            if (clean(apartmentCode) != null) predicate = cb.and(predicate,
                    cb.like(cb.lower(apartment.get("apartmentCode")), pattern(apartmentCode), '!'));
            if (clean(trackingCode) != null) predicate = cb.and(predicate,
                    cb.like(cb.lower(root.get("trackingCode")), pattern(trackingCode), '!'));
            return predicate;
        };
        return PageResponse.from(parcels.findAll(spec, pageable).map(p ->
                response(p, false, false)));
    }

    private static String pattern(String value) {
        return "%" + value.trim().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    @Transactional(readOnly = true)
    public ParcelResponse get(Long id, String email) {
        Long userId = actor(email);
        Parcel parcel = parcels.findById(id).orElseThrow(() -> new ResourceNotFoundException("Parcel not found"));
        requireRead(userId, parcel);
        boolean staff = access.isAdmin(userId) || staffBuildings(userId)
                .contains(parcel.getApartment().getBuilding().getBuildingId());
        return response(parcel, true, staff);
    }

    @Transactional
    public ParcelResponse changeStatus(Long id, ChangeParcelStatusRequest request, String email) {
        if (request.status() == ParcelStatus.HANDED_OVER) throw new BadRequestException("Use the handover endpoint");
        return transition(id, request.status(), request.reason(), email);
    }

    @Transactional
    public ParcelResponse handover(Long id, String email) {
        return transition(id, ParcelStatus.HANDED_OVER, null, email);
    }

    private ParcelResponse transition(Long id, ParcelStatus next, ParcelReason reason, String email) {
        Long userId = actor(email);
        Parcel parcel = parcels.findForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Parcel not found"));
        requireAssigned(userId, parcel.getApartment().getBuilding().getBuildingId());
        if (next == null || !parcel.getStatus().canTransitionTo(next)) {
            throw new ConflictException("Invalid parcel status transition");
        }
        boolean needsReason = next == ParcelStatus.EXCEPTION || next == ParcelStatus.RETURNED;
        if (needsReason != (reason != null)) throw new BadRequestException("Reason required only for exception or return");
        Instant now = Instant.now();
        parcel.transition(next, userId, now);
        events.save(new ParcelEvent(id, next.name(), userId, now, reason));
        return response(parcel, true, true);
    }

    private ParcelResponse response(Parcel p, boolean includeEvents, boolean staff) {
        List<ParcelResponse.Event> history = includeEvents
                ? events.findByParcelIdOrderByOccurredAtAscIdAsc(p.getId()).stream()
                    .map(e -> new ParcelResponse.Event(e.getEventType(), e.getOccurredAt(),
                            staff ? e.getActorUserId() : null, e.getReason())).toList()
                : List.of();
        return new ParcelResponse(p.getId(), p.getApartment().getApartmentId(), p.getApartment().getApartmentCode(),
                p.getApartment().getBuilding().getBuildingId(), p.getCarrier(), p.getTrackingCode(), p.getStatus(),
                p.getReceivedAt(), p.getHandedOverAt(), staff ? p.getHandedOverBy() : null, history);
    }
}
