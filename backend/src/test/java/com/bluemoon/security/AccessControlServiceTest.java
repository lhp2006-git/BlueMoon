package com.bluemoon.security;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ApartmentOwnership;
import com.bluemoon.apartment.entity.ResidencyStatus;
import com.bluemoon.apartment.repository.ApartmentOwnershipRepository;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.apartment.repository.ApartmentResidentRepository;
import com.bluemoon.building.entity.Building;
import com.bluemoon.building.repository.BuildingUserRoleRepository;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.resident.entity.Resident;
import com.bluemoon.resident.entity.ResidentStatus;
import com.bluemoon.resident.repository.ResidentRepository;
import com.bluemoon.user.repository.UserRoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccessControlServiceTest {

    @Mock private UserRoleRepository userRoleRepository;
    @Mock private BuildingUserRoleRepository buildingUserRoleRepository;
    @Mock private ApartmentRepository apartmentRepository;
    @Mock private ResidentRepository residentRepository;
    @Mock private ApartmentOwnershipRepository ownershipRepository;
    @Mock private ApartmentResidentRepository apartmentResidentRepository;

    @Mock private Building buildingA;
    @Mock private Apartment apartmentA101;
    @Mock private Resident resident1;
    @Mock private ApartmentOwnership ownership1;

    private AccessControlService accessControlService;

    @BeforeEach
    void setUp() {
        accessControlService = new AccessControlService(
                userRoleRepository, buildingUserRoleRepository, apartmentRepository,
                residentRepository, ownershipRepository, apartmentResidentRepository
        );
    }

    @Test
    void requireBuildingAccess_adminAllowed_assignedStaffAllowed_unassignedStaffDenied() {
        // ADMIN allowed everywhere
        when(userRoleRepository.existsByIdUserIdAndRoleRoleCode(1L, "ADMIN")).thenReturn(true);
        assertThatCode(() -> accessControlService.requireBuildingAccess(1L, 99L)).doesNotThrowAnyException();

        // Staff assigned to building 10 allowed
        when(userRoleRepository.existsByIdUserIdAndRoleRoleCode(2L, "ADMIN")).thenReturn(false);
        when(userRoleRepository.existsByIdUserIdAndRoleRoleCode(2L, "MANAGER")).thenReturn(true);
        when(buildingUserRoleRepository.existsByIdBuildingIdAndIdUserIdAndRoleRoleCode(10L, 2L, "MANAGER")).thenReturn(true);
        assertThatCode(() -> accessControlService.requireBuildingAccess(2L, 10L)).doesNotThrowAnyException();

        // Same staff accessing unassigned building 20 -> ForbiddenException
        when(buildingUserRoleRepository.existsByIdBuildingIdAndIdUserIdAndRoleRoleCode(20L, 2L, "MANAGER")).thenReturn(false);
        assertThatThrownBy(() -> accessControlService.requireBuildingAccess(2L, 20L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void requireApartmentAccess_residentAllowedOwnApartment_deniedOtherApartment() {
        when(userRoleRepository.existsByIdUserIdAndRoleRoleCode(3L, "ADMIN")).thenReturn(false);
        when(apartmentRepository.findById(101L)).thenReturn(Optional.of(apartmentA101));
        when(apartmentA101.getBuilding()).thenReturn(buildingA);
        when(buildingA.getBuildingId()).thenReturn(10L);
        when(residentRepository.findByUserUserId(3L)).thenReturn(Optional.of(resident1));
        when(resident1.getResidentId()).thenReturn(30L);
        when(resident1.getStatus()).thenReturn(ResidentStatus.ACTIVE);

        // Resident owns apartment 101 -> allowed
        when(ownership1.getResident()).thenReturn(resident1);
        when(ownership1.getValidFrom()).thenReturn(java.time.LocalDate.of(2000, 1, 1));
        when(ownershipRepository.findByApartmentApartmentId(101L)).thenReturn(List.of(ownership1));
        when(apartmentResidentRepository.findByApartmentApartmentIdAndResidentStatus(101L, ResidencyStatus.ACTIVE))
                .thenReturn(List.of());
        assertThatCode(() -> accessControlService.requireApartmentAccess(3L, 101L)).doesNotThrowAnyException();

        // Resident has no ownership/residency on apartment 102 -> ForbiddenException
        when(apartmentRepository.findById(102L)).thenReturn(Optional.of(apartmentA101));
        when(ownershipRepository.findByApartmentApartmentId(102L)).thenReturn(List.of());
        when(apartmentResidentRepository.findByApartmentApartmentIdAndResidentStatus(102L, ResidencyStatus.ACTIVE))
                .thenReturn(List.of());
        assertThatThrownBy(() -> accessControlService.requireApartmentAccess(3L, 102L))
                .isInstanceOf(ForbiddenException.class);
    }
}
