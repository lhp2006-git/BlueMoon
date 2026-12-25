package com.bluemoon.apartment.service;

import com.bluemoon.apartment.dto.CreateApartmentOwnershipRequest;
import com.bluemoon.apartment.dto.OwnershipResponse;
import com.bluemoon.apartment.dto.UpdateApartmentOwnershipRequest;
import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ApartmentOwnership;
import com.bluemoon.apartment.mapper.ApartmentMapper;
import com.bluemoon.apartment.repository.ApartmentOwnershipRepository;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.building.entity.Building;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.resident.entity.Resident;
import com.bluemoon.resident.repository.ResidentRepository;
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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApartmentOwnershipServiceTest {

    @Mock private ApartmentRepository apartmentRepository;
    @Mock private ApartmentOwnershipRepository ownershipRepository;
    @Mock private ResidentRepository residentRepository;
    @Mock private UserRepository userRepository;
    @Mock private AccessControlService accessControlService;

    @Mock private User managerUser;
    @Mock private Building building;
    @Mock private Apartment apartment;
    @Mock private Resident owner1;
    @Mock private Resident owner2;

    private ApartmentOwnershipService ownershipService;

    @BeforeEach
    void setUp() {
        ownershipService = new ApartmentOwnershipService(
                apartmentRepository,
                ownershipRepository,
                residentRepository,
                userRepository,
                accessControlService,
                new ApartmentMapper()
        );
    }

    private void stubManagerAndApartment() {
        when(userRepository.findByEmailIgnoreCase("manager@bluemoon.vn")).thenReturn(Optional.of(managerUser));
        when(managerUser.getUserId()).thenReturn(2L);
        when(apartmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(apartment));
        when(apartment.getBuilding()).thenReturn(building);
        when(building.getBuildingId()).thenReturn(10L);
    }

    @Test
    void createOwnership_coOwnersSumTo100_shouldSucceed() {
        stubManagerAndApartment();
        when(apartment.getApartmentId()).thenReturn(100L);
        when(owner1.getResidentId()).thenReturn(1L);
        when(owner2.getResidentId()).thenReturn(2L);
        when(residentRepository.findById(2L)).thenReturn(Optional.of(owner2));

        ApartmentOwnership existing60 = ApartmentOwnership.create(
                apartment, owner1, new BigDecimal("60.00"), LocalDate.of(2026, 1, 1), null
        );
        when(ownershipRepository.findByApartmentApartmentId(100L)).thenReturn(List.of(existing60));
        when(ownershipRepository.save(any(ApartmentOwnership.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateApartmentOwnershipRequest request = new CreateApartmentOwnershipRequest(
                2L, new BigDecimal("40.00"), LocalDate.of(2026, 1, 1), null
        );

        OwnershipResponse response = ownershipService.createOwnership(100L, request, "manager@bluemoon.vn");

        assertThat(response.residentId()).isEqualTo(2L);
        assertThat(response.ownershipShare()).isEqualByComparingTo("40.00");
    }

    @Test
    void createOwnership_coOwnersExceed100_shouldThrowConflict() {
        stubManagerAndApartment();
        when(owner1.getResidentId()).thenReturn(1L);
        when(owner2.getResidentId()).thenReturn(2L);
        when(residentRepository.findById(2L)).thenReturn(Optional.of(owner2));

        ApartmentOwnership existing60 = ApartmentOwnership.create(
                apartment, owner1, new BigDecimal("60.00"), LocalDate.of(2026, 1, 1), null
        );
        when(ownershipRepository.findByApartmentApartmentId(100L)).thenReturn(List.of(existing60));

        CreateApartmentOwnershipRequest request = new CreateApartmentOwnershipRequest(
                2L, new BigDecimal("50.00"), LocalDate.of(2026, 6, 1), null
        );

        assertThatThrownBy(() -> ownershipService.createOwnership(100L, request, "manager@bluemoon.vn"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("exceeds 100%");
    }

    @Test
    void createOwnership_nonOverlappingTransferAfterPreviousEnded_shouldSucceed() {
        stubManagerAndApartment();
        when(apartment.getApartmentId()).thenReturn(100L);
        when(owner2.getResidentId()).thenReturn(2L);
        when(residentRepository.findById(2L)).thenReturn(Optional.of(owner2));

        ApartmentOwnership previous = ApartmentOwnership.create(
                apartment, owner1, new BigDecimal("100.00"), LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31)
        );
        when(ownershipRepository.findByApartmentApartmentId(100L)).thenReturn(List.of(previous));
        when(ownershipRepository.save(any(ApartmentOwnership.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateApartmentOwnershipRequest request = new CreateApartmentOwnershipRequest(
                2L, new BigDecimal("100.00"), LocalDate.of(2026, 1, 1), null
        );

        OwnershipResponse response = ownershipService.createOwnership(100L, request, "manager@bluemoon.vn");
        assertThat(response.ownershipShare()).isEqualByComparingTo("100.00");
    }

    @Test
    void createOwnership_overlappingSameResident_shouldThrowConflict() {
        stubManagerAndApartment();
        when(owner1.getResidentId()).thenReturn(1L);
        when(residentRepository.findById(1L)).thenReturn(Optional.of(owner1));

        ApartmentOwnership existing = ApartmentOwnership.create(
                apartment, owner1, new BigDecimal("40.00"), LocalDate.of(2026, 1, 1), null
        );
        when(ownershipRepository.findByApartmentApartmentId(100L)).thenReturn(List.of(existing));

        CreateApartmentOwnershipRequest request = new CreateApartmentOwnershipRequest(
                1L, new BigDecimal("20.00"), LocalDate.of(2026, 3, 1), null
        );

        assertThatThrownBy(() -> ownershipService.createOwnership(100L, request, "manager@bluemoon.vn"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("overlapping ownership");
    }

    @Test
    void createOwnership_invalidShareOrDates_shouldThrowBadRequest() {
        stubManagerAndApartment();

        CreateApartmentOwnershipRequest badShare = new CreateApartmentOwnershipRequest(
                1L, new BigDecimal("0.00"), LocalDate.of(2026, 1, 1), null
        );
        assertThatThrownBy(() -> ownershipService.createOwnership(100L, badShare, "manager@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class);

        CreateApartmentOwnershipRequest badDates = new CreateApartmentOwnershipRequest(
                1L, new BigDecimal("50.00"), LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 30)
        );
        assertThatThrownBy(() -> ownershipService.createOwnership(100L, badDates, "manager@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void createOwnership_unauthorizedManagerForBuilding_shouldThrowForbidden() {
        stubManagerAndApartment();
        doThrow(new ForbiddenException("Manager access required for building 10"))
                .when(accessControlService).requireBuildingManagerAccess(2L, 10L);

        CreateApartmentOwnershipRequest request = new CreateApartmentOwnershipRequest(
                1L, new BigDecimal("100.00"), LocalDate.of(2026, 1, 1), null
        );

        assertThatThrownBy(() -> ownershipService.createOwnership(100L, request, "manager@bluemoon.vn"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void updateOwnership_endValidToWithoutDeletingHistory_shouldSucceed() {
        stubManagerAndApartment();
        when(apartment.getApartmentId()).thenReturn(100L);
        when(owner1.getResidentId()).thenReturn(1L);

        ApartmentOwnership existing = mock(ApartmentOwnership.class);
        when(existing.getOwnershipId()).thenReturn(50L);
        when(existing.getApartment()).thenReturn(apartment);
        when(existing.getResident()).thenReturn(owner1);
        when(existing.getOwnershipShare()).thenReturn(new BigDecimal("100.00"));
        when(existing.getValidFrom()).thenReturn(LocalDate.of(2026, 1, 1));
        when(existing.getValidTo()).thenReturn(LocalDate.of(2026, 12, 31));

        when(ownershipRepository.findById(50L)).thenReturn(Optional.of(existing));
        when(ownershipRepository.findByApartmentApartmentId(100L)).thenReturn(List.of(existing));
        when(ownershipRepository.save(existing)).thenReturn(existing);

        UpdateApartmentOwnershipRequest request = new UpdateApartmentOwnershipRequest(
                new BigDecimal("100.00"), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)
        );

        OwnershipResponse response = ownershipService.updateOwnership(100L, 50L, request, "manager@bluemoon.vn");
        assertThat(response.validTo()).isEqualTo(LocalDate.of(2026, 12, 31));
    }
}
