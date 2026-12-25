package com.bluemoon.fee.service;

import com.bluemoon.building.entity.Building;
import com.bluemoon.building.repository.BuildingRepository;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.fee.dto.CreateFeeTypeRequest;
import com.bluemoon.fee.dto.FeeTypeResponse;
import com.bluemoon.fee.entity.FeeCalculationMethod;
import com.bluemoon.fee.entity.FeeType;
import com.bluemoon.fee.mapper.FeeTypeMapper;
import com.bluemoon.fee.repository.FeeTypeRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeeTypeServiceTest {

    @Mock private FeeTypeRepository feeTypeRepository;
    @Mock private BuildingRepository buildingRepository;
    @Mock private ApartmentRepository apartmentRepository;
    @Mock private UserRepository userRepository;
    @Mock private AccessControlService accessControlService;

    @Mock private User actorUser;
    @Mock private Building building;

    private FeeTypeService feeTypeService;

    @BeforeEach
    void setUp() {
        feeTypeService = new FeeTypeService(
                feeTypeRepository,
                buildingRepository,
                apartmentRepository,
                userRepository,
                accessControlService,
                new FeeCalculationEngine(),
                new FeeTypeMapper()
        );
    }

    @Test
    void createFeeType_buildingSpecificPolicy_shouldSucceed() {
        when(userRepository.findByEmailIgnoreCase("manager@bluemoon.vn")).thenReturn(Optional.of(actorUser));
        when(actorUser.getUserId()).thenReturn(2L);
        when(buildingRepository.findById(10L)).thenReturn(Optional.of(building));
        when(building.getBuildingId()).thenReturn(10L);
        when(feeTypeRepository.findActiveByScopeAndName(10L, "Management Fee")).thenReturn(List.of());
        when(feeTypeRepository.save(any(FeeType.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateFeeTypeRequest request = new CreateFeeTypeRequest(
                10L, "Management Fee", "Building A rate",
                FeeCalculationMethod.PER_AREA, new BigDecimal("18500.5"),
                LocalDate.of(2026, 1, 1), null
        );

        FeeTypeResponse response = feeTypeService.createFeeType(request, "manager@bluemoon.vn");

        assertThat(response.buildingId()).isEqualTo(10L);
        assertThat(response.unitPrice()).isEqualByComparingTo("18500.50");
    }

    @Test
    void createFeeType_globalByNonAdmin_shouldThrowForbidden() {
        when(userRepository.findByEmailIgnoreCase("manager@bluemoon.vn")).thenReturn(Optional.of(actorUser));
        when(actorUser.getUserId()).thenReturn(2L);
        when(accessControlService.isAdmin(2L)).thenReturn(false);

        CreateFeeTypeRequest request = new CreateFeeTypeRequest(
                null, "Global Parking", null,
                FeeCalculationMethod.FIXED, new BigDecimal("120000.00"),
                LocalDate.of(2026, 1, 1), null
        );

        assertThatThrownBy(() -> feeTypeService.createFeeType(request, "manager@bluemoon.vn"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void createFeeType_overlappingActivePricing_shouldThrowConflict() {
        when(userRepository.findByEmailIgnoreCase("admin@bluemoon.vn")).thenReturn(Optional.of(actorUser));
        when(actorUser.getUserId()).thenReturn(1L);
        when(accessControlService.isAdmin(1L)).thenReturn(true);

        FeeType existing = FeeType.create(
                null, "Water Fee", null, FeeCalculationMethod.METERED,
                new BigDecimal("12000.00"), LocalDate.of(2026, 1, 1), null
        );
        when(feeTypeRepository.findActiveByScopeAndName(null, "Water Fee")).thenReturn(List.of(existing));

        CreateFeeTypeRequest request = new CreateFeeTypeRequest(
                null, "Water Fee", null,
                FeeCalculationMethod.METERED, new BigDecimal("14000.00"),
                LocalDate.of(2026, 6, 1), null
        );

        assertThatThrownBy(() -> feeTypeService.createFeeType(request, "admin@bluemoon.vn"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void createFeeType_effectiveToBeforeEffectiveFrom_shouldThrowBadRequest() {
        when(userRepository.findByEmailIgnoreCase("admin@bluemoon.vn")).thenReturn(Optional.of(actorUser));
        when(actorUser.getUserId()).thenReturn(1L);
        when(accessControlService.isAdmin(1L)).thenReturn(true);

        CreateFeeTypeRequest request = new CreateFeeTypeRequest(
                null, "Invalid Date Fee", null,
                FeeCalculationMethod.FIXED, new BigDecimal("50000.00"),
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 5, 1)
        );

        assertThatThrownBy(() -> feeTypeService.createFeeType(request, "admin@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class);
    }
}
