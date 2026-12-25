package com.bluemoon.apartment.service;

import com.bluemoon.apartment.dto.ContractResponse;
import com.bluemoon.apartment.dto.CreateContractRequest;
import com.bluemoon.apartment.dto.UpdateContractRequest;
import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.Contract;
import com.bluemoon.apartment.entity.ContractStatus;
import com.bluemoon.apartment.mapper.ApartmentMapper;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.apartment.repository.ContractRepository;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContractServiceTest {

    @Mock private ContractRepository contractRepository;
    @Mock private ApartmentRepository apartmentRepository;
    @Mock private ResidentRepository residentRepository;
    @Mock private UserRepository userRepository;
    @Mock private AccessControlService accessControlService;

    @Mock private User managerUser;
    @Mock private Building building;
    @Mock private Apartment apartment;
    @Mock private Resident lessor;
    @Mock private Resident tenant;

    private ContractService contractService;

    @BeforeEach
    void setUp() {
        contractService = new ContractService(
                contractRepository,
                apartmentRepository,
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
    void createContract_validActiveContract_shouldSucceed() {
        stubManagerAndApartment();
        when(apartment.getApartmentId()).thenReturn(100L);
        when(lessor.getResidentId()).thenReturn(1L);
        when(tenant.getResidentId()).thenReturn(2L);
        when(contractRepository.existsByContractNumber("HD-2026-001")).thenReturn(false);
        when(residentRepository.findById(1L)).thenReturn(Optional.of(lessor));
        when(residentRepository.findById(2L)).thenReturn(Optional.of(tenant));
        when(contractRepository.findByApartmentApartmentIdAndContractStatus(100L, ContractStatus.ACTIVE))
                .thenReturn(List.of());
        when(contractRepository.save(any(Contract.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateContractRequest request = new CreateContractRequest(
                100L, 1L, 2L, "HD-2026-001",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                new BigDecimal("12000000.00"), new BigDecimal("24000000.00"),
                ContractStatus.ACTIVE, "1-year lease"
        );

        ContractResponse response = contractService.createContract(request, "manager@bluemoon.vn");

        assertThat(response.contractNumber()).isEqualTo("HD-2026-001");
        assertThat(response.contractStatus()).isEqualTo(ContractStatus.ACTIVE);
    }

    @Test
    void createContract_duplicateContractNumber_shouldThrowConflict() {
        stubManagerAndApartment();
        when(contractRepository.existsByContractNumber("HD-DUP")).thenReturn(true);

        CreateContractRequest request = new CreateContractRequest(
                100L, 1L, 2L, "HD-DUP",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                new BigDecimal("10000000.00"), BigDecimal.ZERO,
                ContractStatus.DRAFT, null
        );

        assertThatThrownBy(() -> contractService.createContract(request, "manager@bluemoon.vn"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void createContract_overlappingActiveContract_shouldThrowConflict() {
        stubManagerAndApartment();
        when(apartment.getApartmentId()).thenReturn(100L);
        when(contractRepository.existsByContractNumber("HD-2026-002")).thenReturn(false);
        when(residentRepository.findById(1L)).thenReturn(Optional.of(lessor));
        when(residentRepository.findById(2L)).thenReturn(Optional.of(tenant));

        Contract existingActive = Contract.create(
                apartment, lessor, tenant, "HD-2026-001",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                new BigDecimal("12000000.00"), BigDecimal.ZERO, ContractStatus.ACTIVE, null
        );
        when(contractRepository.findByApartmentApartmentIdAndContractStatus(100L, ContractStatus.ACTIVE))
                .thenReturn(List.of(existingActive));

        CreateContractRequest request = new CreateContractRequest(
                100L, 1L, 2L, "HD-2026-002",
                LocalDate.of(2026, 6, 1), LocalDate.of(2027, 5, 31),
                new BigDecimal("13000000.00"), BigDecimal.ZERO,
                ContractStatus.ACTIVE, null
        );

        assertThatThrownBy(() -> contractService.createContract(request, "manager@bluemoon.vn"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("overlapping ACTIVE");
    }

    @Test
    void createContract_endDateBeforeStartDateOrSameParties_shouldThrowBadRequest() {
        stubManagerAndApartment();

        CreateContractRequest badDates = new CreateContractRequest(
                100L, 1L, 2L, "HD-BAD-DATE",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 5, 31),
                new BigDecimal("10000000.00"), BigDecimal.ZERO,
                ContractStatus.DRAFT, null
        );
        assertThatThrownBy(() -> contractService.createContract(badDates, "manager@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class);

        CreateContractRequest sameParty = new CreateContractRequest(
                100L, 1L, 1L, "HD-SAME-PARTY",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                new BigDecimal("10000000.00"), BigDecimal.ZERO,
                ContractStatus.DRAFT, null
        );
        assertThatThrownBy(() -> contractService.createContract(sameParty, "manager@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void updateContract_reactivatingTerminatedContract_shouldThrowConflict() {
        stubManagerAndApartment();
        when(apartment.getApartmentId()).thenReturn(100L);
        Contract terminated = Contract.create(
                apartment, lessor, tenant, "HD-OLD",
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("10000000.00"), BigDecimal.ZERO, ContractStatus.TERMINATED, null
        );
        when(contractRepository.findById(10L)).thenReturn(Optional.of(terminated));

        UpdateContractRequest request = new UpdateContractRequest(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                new BigDecimal("11000000.00"), BigDecimal.ZERO, ContractStatus.ACTIVE, null
        );

        assertThatThrownBy(() -> contractService.updateContract(10L, request, "manager@bluemoon.vn"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("TERMINATED");
    }

    @Test
    void createContract_unauthorizedManagerForBuilding_shouldThrowForbidden() {
        stubManagerAndApartment();
        doThrow(new ForbiddenException("Manager access required for building 10"))
                .when(accessControlService).requireBuildingManagerAccess(2L, 10L);

        CreateContractRequest request = new CreateContractRequest(
                100L, 1L, 2L, "HD-FORBIDDEN",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                new BigDecimal("10000000.00"), BigDecimal.ZERO,
                ContractStatus.DRAFT, null
        );

        assertThatThrownBy(() -> contractService.createContract(request, "manager@bluemoon.vn"))
                .isInstanceOf(ForbiddenException.class);
    }
}
