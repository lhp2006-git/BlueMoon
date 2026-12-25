package com.bluemoon.security;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ResidencyStatus;
import com.bluemoon.apartment.repository.ApartmentOwnershipRepository;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.apartment.repository.ApartmentResidentRepository;
import com.bluemoon.building.repository.BuildingUserRoleRepository;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.resident.entity.Resident;
import com.bluemoon.resident.entity.ResidentStatus;
import com.bluemoon.apartment.entity.ApartmentOwnership;
import com.bluemoon.apartment.entity.ApartmentResident;
import com.bluemoon.resident.repository.ResidentRepository;
import com.bluemoon.user.repository.UserRoleRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Service-layer authorization guard enforcing:
 * - ADMIN: full access across all buildings and apartments.
 * - MANAGER / ACCOUNTANT: restricted to buildings assigned in building_user_roles.
 * - RESIDENT: restricted to apartments where their resident profile holds active ownership or active residency.
 */
@Service
public class AccessControlService {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_MANAGER = "MANAGER";
    public static final String ROLE_ACCOUNTANT = "ACCOUNTANT";
    public static final String ROLE_RESIDENT = "RESIDENT";

    private final UserRoleRepository userRoleRepository;
    private final BuildingUserRoleRepository buildingUserRoleRepository;
    private final ApartmentRepository apartmentRepository;
    private final ResidentRepository residentRepository;
    private final ApartmentOwnershipRepository ownershipRepository;
    private final ApartmentResidentRepository apartmentResidentRepository;

    public AccessControlService(
            UserRoleRepository userRoleRepository,
            BuildingUserRoleRepository buildingUserRoleRepository,
            ApartmentRepository apartmentRepository,
            ResidentRepository residentRepository,
            ApartmentOwnershipRepository ownershipRepository,
            ApartmentResidentRepository apartmentResidentRepository
    ) {
        this.userRoleRepository = userRoleRepository;
        this.buildingUserRoleRepository = buildingUserRoleRepository;
        this.apartmentRepository = apartmentRepository;
        this.residentRepository = residentRepository;
        this.ownershipRepository = ownershipRepository;
        this.apartmentResidentRepository = apartmentResidentRepository;
    }

    public boolean isAdmin(Long userId) {
        return userRoleRepository.existsByIdUserIdAndRoleRoleCode(userId, ROLE_ADMIN);
    }

    public void requireBuildingAccess(Long userId, Long buildingId) {
        if (isAdmin(userId)) {
            return;
        }
        boolean hasBuildingRole = hasBuildingStaffRole(userId, buildingId);

        if (!hasBuildingRole) {
            throw new ForbiddenException("Access denied for building " + buildingId);
        }
    }

    public void requireApartmentAccess(Long userId, Long apartmentId) {
        if (isAdmin(userId)) {
            return;
        }
        Apartment apartment = apartmentRepository.findById(apartmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found"));

        Long buildingId = apartment.getBuilding().getBuildingId();
        boolean hasBuildingStaffAccess = hasBuildingStaffRole(userId, buildingId);

        if (hasBuildingStaffAccess) {
            return;
        }

        Optional<Resident> residentOpt = residentRepository.findByUserUserId(userId);
        if (residentOpt.filter(r -> r.getStatus() == ResidentStatus.ACTIVE).isPresent()) {
            Long residentId = residentOpt.get().getResidentId();
            boolean isActiveOwner = ownershipRepository
                    .findByApartmentApartmentId(apartmentId)
                    .stream()
                    .filter(this::isCurrentOwnership)
                    .anyMatch(o -> o.getResident().getResidentId().equals(residentId));
            boolean isActiveResident = apartmentResidentRepository
                    .findByApartmentApartmentIdAndResidentStatus(apartmentId, ResidencyStatus.ACTIVE)
                    .stream()
                    .filter(this::isCurrentResidency)
                    .anyMatch(ar -> ar.getResident().getResidentId().equals(residentId));

            if (isActiveOwner || isActiveResident) {
                return;
            }
        }

        throw new ForbiddenException("Access denied for apartment " + apartmentId);
    }

    public void requireBuildingManagerAccess(Long userId, Long buildingId) {
        if (isAdmin(userId)) {
            return;
        }
        boolean isBuildingManager = userRoleRepository.existsByIdUserIdAndRoleRoleCode(userId, ROLE_MANAGER) && buildingUserRoleRepository
                .existsByIdBuildingIdAndIdUserIdAndRoleRoleCode(buildingId, userId, ROLE_MANAGER);
        if (!isBuildingManager) {
            throw new ForbiddenException("Manager access required for building " + buildingId);
        }
    }

    public boolean isStaff(Long userId) {
        return isAdmin(userId)
                || userRoleRepository.existsByIdUserIdAndRoleRoleCode(userId, ROLE_MANAGER)
                || userRoleRepository.existsByIdUserIdAndRoleRoleCode(userId, ROLE_ACCOUNTANT);
    }

    public List<Long> getAccessibleBuildingIds(Long userId) {
        return buildingUserRoleRepository.findByIdUserId(userId)
                .stream()
                .filter(bur -> (ROLE_MANAGER.equals(bur.getRole().getRoleCode()) || ROLE_ACCOUNTANT.equals(bur.getRole().getRoleCode()))
                        && userRoleRepository.existsByIdUserIdAndRoleRoleCode(userId, bur.getRole().getRoleCode()))
                .map(bur -> bur.getId().getBuildingId())
                .distinct()
                .toList();
    }

    public List<Long> getManagedBuildingIds(Long userId) {
        return getAccessibleBuildingIds(userId).stream().filter(id -> buildingUserRoleRepository
                .existsByIdBuildingIdAndIdUserIdAndRoleRoleCode(id, userId, ROLE_MANAGER)
                && userRoleRepository.existsByIdUserIdAndRoleRoleCode(userId, ROLE_MANAGER)).toList();
    }

    public void requireBuildingVisibility(Long userId, Long buildingId) {
        if (buildingId == null || isAdmin(userId)) return;
        if (getAccessibleBuildingIds(userId).contains(buildingId)) return;
        for (Long apartmentId : getAccessibleApartmentIdsForResident(userId)) {
            if (apartmentRepository.findById(apartmentId).map(a -> a.getBuilding().getBuildingId().equals(buildingId)).orElse(false)) return;
        }
        throw new ForbiddenException("Building access denied");
    }

    public boolean canManageResident(Long userId, Long residentId) {
        if (isAdmin(userId)) return true;
        List<Long> buildings = getManagedBuildingIds(userId);
        if (buildings.isEmpty()) return false;
        return ownershipRepository.findByResidentResidentId(residentId).stream().anyMatch(o ->
                buildings.contains(o.getApartment().getBuilding().getBuildingId()) && isCurrentOwnership(o))
                || apartmentResidentRepository.findByResidentResidentId(residentId).stream().anyMatch(r ->
                buildings.contains(r.getApartment().getBuilding().getBuildingId()) && isCurrentResidency(r));
    }

    public boolean canAccessResident(Long userId, Long residentId) {
        if (isAdmin(userId)) return true;
        List<Long> buildings = getAccessibleBuildingIds(userId);
        if (buildings.isEmpty()) return false;
        return ownershipRepository.findByResidentResidentId(residentId).stream().anyMatch(o ->
                buildings.contains(o.getApartment().getBuilding().getBuildingId()) && isCurrentOwnership(o))
                || apartmentResidentRepository.findByResidentResidentId(residentId).stream().anyMatch(r ->
                buildings.contains(r.getApartment().getBuilding().getBuildingId()) && isCurrentResidency(r));
    }

    private boolean hasBuildingStaffRole(Long userId, Long buildingId) {
        return (userRoleRepository.existsByIdUserIdAndRoleRoleCode(userId, ROLE_MANAGER)
                && buildingUserRoleRepository.existsByIdBuildingIdAndIdUserIdAndRoleRoleCode(buildingId, userId, ROLE_MANAGER))
                || (userRoleRepository.existsByIdUserIdAndRoleRoleCode(userId, ROLE_ACCOUNTANT)
                && buildingUserRoleRepository.existsByIdBuildingIdAndIdUserIdAndRoleRoleCode(buildingId, userId, ROLE_ACCOUNTANT));
    }

    public List<Long> getAccessibleApartmentIdsForResident(Long userId) {
        Optional<Resident> residentOpt = residentRepository.findByUserUserId(userId);
        if (residentOpt.isEmpty() || residentOpt.get().getStatus() != ResidentStatus.ACTIVE) {
            return List.of();
        }
        Long residentId = residentOpt.get().getResidentId();
        java.util.Set<Long> apartmentIds = new java.util.LinkedHashSet<>();
        // Include ownerships with an end date when they are still current.
        for (ApartmentOwnership ownership : ownershipRepository.findByResidentResidentId(residentId)) {
            if (isCurrentOwnership(ownership)) apartmentIds.add(ownership.getApartment().getApartmentId());
        }
        apartmentResidentRepository.findByResidentResidentId(residentId)
                .stream()
                .filter(this::isCurrentResidency)
                .forEach(ar -> apartmentIds.add(ar.getApartment().getApartmentId()));
        return List.copyOf(apartmentIds);
    }

    private LocalDate today() {
        return LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    private boolean isCurrentOwnership(ApartmentOwnership ownership) {
        LocalDate date = today();
        return !ownership.getValidFrom().isAfter(date)
                && (ownership.getValidTo() == null || !ownership.getValidTo().isBefore(date));
    }

    private boolean isCurrentResidency(ApartmentResident residency) {
        LocalDate date = today();
        return residency.getResidentStatus() == ResidencyStatus.ACTIVE
                && !residency.getMoveInDate().isAfter(date)
                && (residency.getMoveOutDate() == null || !residency.getMoveOutDate().isBefore(date));
    }
}
