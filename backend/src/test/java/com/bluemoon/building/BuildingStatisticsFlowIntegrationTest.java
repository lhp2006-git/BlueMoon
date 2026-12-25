package com.bluemoon.building;

import com.bluemoon.apartment.dto.ApartmentResponse;
import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ApartmentStatus;
import com.bluemoon.apartment.entity.ResidencyStatus;
import com.bluemoon.apartment.mapper.ApartmentMapper;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.apartment.repository.ApartmentResidentRepository;
import com.bluemoon.apartment.service.ApartmentService;
import com.bluemoon.building.dto.BuildingResponse;
import com.bluemoon.building.dto.BuildingStatisticsResponse;
import com.bluemoon.building.entity.Building;
import com.bluemoon.building.entity.BuildingStatus;
import com.bluemoon.building.entity.BuildingUserRole;
import com.bluemoon.building.mapper.BuildingMapper;
import com.bluemoon.building.repository.BuildingRepository;
import com.bluemoon.building.repository.BuildingUserRoleRepository;
import com.bluemoon.building.service.BuildingService;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.RoleRepository;
import com.bluemoon.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BuildingStatisticsFlowIntegrationTest {

    @Mock private BuildingRepository buildingRepository;
    @Mock private BuildingUserRoleRepository buildingUserRoleRepository;
    @Mock private ApartmentRepository apartmentRepository;
    @Mock private ApartmentResidentRepository apartmentResidentRepository;
    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private AccessControlService accessControlService;

    private BuildingService buildingService;
    private ApartmentService apartmentService;

    private User admin;
    private User managerA;
    private Building buildingA;
    private Building buildingB;

    @BeforeEach
    void setUp() {
        buildingService = new BuildingService(
                buildingRepository,
                buildingUserRoleRepository,
                apartmentRepository,
                userRepository,
                roleRepository,
                accessControlService,
                new BuildingMapper()
        );
        apartmentService = new ApartmentService(
                apartmentRepository,
                buildingRepository,
                apartmentResidentRepository,
                userRepository,
                accessControlService,
                new ApartmentMapper()
        );

        admin = User.create("admin@bluemoon.vn", "hash", "Admin", "0900000001");
        ReflectionTestUtils.setField(admin, "userId", 1L);

        managerA = User.create("manager@bluemoon.vn", "hash", "Manager A", "0900000002");
        ReflectionTestUtils.setField(managerA, "userId", 2L);

        buildingA = Building.create("BL-A", "BlueMoon Alpha", "100 Cau Giay, Ha Noi");
        ReflectionTestUtils.setField(buildingA, "buildingId", 10L);

        buildingB = Building.create("BL-B", "BlueMoon Beta", "200 Nam Tu Liem, Ha Noi");
        ReflectionTestUtils.setField(buildingB, "buildingId", 20L);
    }

    @Test
    void listBuildings_fetchesBatchStatsWithoutNPlusOne_andCalculatesOccupancyRate() {
        when(userRepository.findByEmailIgnoreCase("admin@bluemoon.vn")).thenReturn(Optional.of(admin));
        when(accessControlService.isAdmin(1L)).thenReturn(true);
        when(buildingRepository.searchBuildings(eq("BlueMoon"), eq(BuildingStatus.ACTIVE), any()))
                .thenReturn(new PageImpl<>(List.of(buildingA, buildingB), PageRequest.of(0, 10), 2));

        ApartmentRepository.BuildingStatsProjection statsA = mockStats(10L, 20, 200L, 150L, 50L, 0L);
        // Building B has 0 apartments -> not returned by GROUP BY, must default to 0 and 0.00%
        when(apartmentRepository.findBuildingStatisticsByBuildingIds(List.of(10L, 20L)))
                .thenReturn(List.of(statsA));

        PageResponse<BuildingResponse> result = buildingService.listBuildings(
                "BlueMoon", BuildingStatus.ACTIVE, "admin@bluemoon.vn", PageRequest.of(0, 10)
        );

        assertThat(result.content()).hasSize(2);

        BuildingResponse resA = result.content().get(0);
        assertThat(resA.buildingCode()).isEqualTo("BL-A");
        assertThat(resA.numberOfFloors()).isEqualTo(20);
        assertThat(resA.totalApartments()).isEqualTo(200L);
        assertThat(resA.occupiedApartments()).isEqualTo(150L);
        assertThat(resA.vacantApartments()).isEqualTo(50L);
        assertThat(resA.occupancyRate()).isEqualByComparingTo("75.00");

        BuildingResponse resB = result.content().get(1);
        assertThat(resB.buildingCode()).isEqualTo("BL-B");
        assertThat(resB.numberOfFloors()).isZero();
        assertThat(resB.totalApartments()).isZero();
        assertThat(resB.occupiedApartments()).isZero();
        assertThat(resB.vacantApartments()).isZero();
        assertThat(resB.occupancyRate()).isEqualByComparingTo("0.00");

        // Verify single batch call (no N+1)
        verify(apartmentRepository).findBuildingStatisticsByBuildingIds(List.of(10L, 20L));
    }

    @Test
    void getBuildingStatistics_emptyBuildingReturnsZeroRate() {
        when(userRepository.findByEmailIgnoreCase("admin@bluemoon.vn")).thenReturn(Optional.of(admin));
        when(buildingRepository.findById(20L)).thenReturn(Optional.of(buildingB));
        when(apartmentRepository.findBuildingStatisticsByBuildingIds(List.of(20L))).thenReturn(List.of());

        BuildingStatisticsResponse stats = buildingService.getBuildingStatistics(20L, "admin@bluemoon.vn");

        assertThat(stats.buildingId()).isEqualTo(20L);
        assertThat(stats.numberOfFloors()).isZero();
        assertThat(stats.totalApartments()).isZero();
        assertThat(stats.occupancyRate()).isEqualByComparingTo("0.00");
    }

    @Test
    void managerCannotAccessUnassignedBuildingStatistics_orApartments() {
        when(userRepository.findByEmailIgnoreCase("manager@bluemoon.vn")).thenReturn(Optional.of(managerA));
        doThrow(new ForbiddenException("No access to building 20"))
                .when(accessControlService).requireBuildingAccess(2L, 20L);

        assertThatThrownBy(() -> buildingService.getBuildingStatistics(20L, "manager@bluemoon.vn"))
                .isInstanceOf(ForbiddenException.class);

        assertThatThrownBy(() -> apartmentService.listApartments(
                20L, null, null, null, "manager@bluemoon.vn", PageRequest.of(0, 10)
        )).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void listApartments_enrichesBuildingNameAndBatchCurrentResidentCounts() {
        when(userRepository.findByEmailIgnoreCase("admin@bluemoon.vn")).thenReturn(Optional.of(admin));
        when(accessControlService.isAdmin(1L)).thenReturn(true);

        Apartment a101 = Apartment.create(buildingA, "A101", 1, new BigDecimal("75.00"), 2);
        a101.setStatus(ApartmentStatus.OCCUPIED);
        ReflectionTestUtils.setField(a101, "apartmentId", 101L);

        Apartment b201 = Apartment.create(buildingB, "B201", 2, new BigDecimal("60.00"), 1);
        ReflectionTestUtils.setField(b201, "apartmentId", 201L);

        when(apartmentRepository.searchAll(null, null, null, null, PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(a101, b201), PageRequest.of(0, 10), 2));

        ApartmentResidentRepository.ApartmentResidentCountProjection count101 =
                mock(ApartmentResidentRepository.ApartmentResidentCountProjection.class);
        when(count101.getApartmentId()).thenReturn(101L);
        when(count101.getActiveCount()).thenReturn(3L);

        when(apartmentResidentRepository.countByApartmentIdsAndStatus(List.of(101L, 201L), ResidencyStatus.ACTIVE))
                .thenReturn(List.of(count101));

        PageResponse<ApartmentResponse> page = apartmentService.listApartments(
                null, null, null, null, "admin@bluemoon.vn", PageRequest.of(0, 10)
        );

        assertThat(page.content()).hasSize(2);
        assertThat(page.content().get(0).buildingName()).isEqualTo("BlueMoon Alpha");
        assertThat(page.content().get(0).currentResidentCount()).isEqualTo(3L);
        assertThat(page.content().get(1).buildingName()).isEqualTo("BlueMoon Beta");
        assertThat(page.content().get(1).currentResidentCount()).isZero();
    }

    @Test
    void managerListBuildings_scopesToAssignedBuildingsOnly() {
        when(userRepository.findByEmailIgnoreCase("manager@bluemoon.vn")).thenReturn(Optional.of(managerA));
        when(accessControlService.isAdmin(2L)).thenReturn(false);

        BuildingUserRole bur = mock(BuildingUserRole.class);
        when(bur.getBuilding()).thenReturn(buildingA);
        when(buildingUserRoleRepository.findByIdUserId(2L)).thenReturn(List.of(bur));
        when(buildingRepository.searchBuildingsByIds(eq(List.of(10L)), eq("Cau Giay"), eq(null), any()))
                .thenReturn(new PageImpl<>(List.of(buildingA), PageRequest.of(0, 10), 1));
        ApartmentRepository.BuildingStatsProjection statsA = mockStats(10L, 10, 4L, 3L, 1L, 0L);
        when(apartmentRepository.findBuildingStatisticsByBuildingIds(List.of(10L)))
                .thenReturn(List.of(statsA));

        PageResponse<BuildingResponse> scoped = buildingService.listBuildings(
                "Cau Giay", null, "manager@bluemoon.vn", PageRequest.of(0, 10)
        );

        assertThat(scoped.content()).hasSize(1);
        assertThat(scoped.content().get(0).buildingId()).isEqualTo(10L);
        assertThat(scoped.content().get(0).occupancyRate()).isEqualByComparingTo("75.00");
    }

    private ApartmentRepository.BuildingStatsProjection mockStats(
            Long buildingId, int floors, long total, long occupied, long vacant, long maintenance
    ) {
        ApartmentRepository.BuildingStatsProjection p = mock(ApartmentRepository.BuildingStatsProjection.class);
        when(p.getBuildingId()).thenReturn(buildingId);
        when(p.getNumberOfFloors()).thenReturn(floors);
        when(p.getTotalApartments()).thenReturn(total);
        when(p.getOccupiedApartments()).thenReturn(occupied);
        when(p.getVacantApartments()).thenReturn(vacant);
        when(p.getMaintenanceApartments()).thenReturn(maintenance);
        return p;
    }
}
