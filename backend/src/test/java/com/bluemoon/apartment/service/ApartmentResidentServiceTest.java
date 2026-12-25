package com.bluemoon.apartment.service;

import com.bluemoon.apartment.dto.ApartmentResidentResponse;
import com.bluemoon.apartment.dto.CreateApartmentResidentRequest;
import com.bluemoon.apartment.dto.MoveOutResidentRequest;
import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ApartmentResident;
import com.bluemoon.apartment.entity.ApartmentStatus;
import com.bluemoon.apartment.entity.Contract;
import com.bluemoon.apartment.entity.ContractStatus;
import com.bluemoon.apartment.entity.RelationType;
import com.bluemoon.apartment.entity.ResidencyStatus;
import com.bluemoon.apartment.mapper.ApartmentMapper;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.apartment.repository.ApartmentResidentRepository;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApartmentResidentServiceTest {

    @Mock private ApartmentRepository apartmentRepository;
    @Mock private ApartmentResidentRepository apartmentResidentRepository;
    @Mock private ResidentRepository residentRepository;
    @Mock private ContractRepository contractRepository;
    @Mock private UserRepository userRepository;
    @Mock private AccessControlService accessControlService;

    @Mock private User managerUser;
    @Mock private Building building;
    @Mock private Apartment apartment;
    @Mock private Resident residentWithoutAccount;
    @Mock private Resident lessorResident;
    @Mock private Contract activeContract;

    private ApartmentResidentService service;

    @BeforeEach
    void setUp() {
        service = new ApartmentResidentService(
                apartmentRepository,
                apartmentResidentRepository,
                residentRepository,
                contractRepository,
                userRepository,
                accessControlService,
                new ApartmentMapper()
        );
    }

    private void stubManagerAndApartment(ApartmentStatus status) {
        when(userRepository.findByEmailIgnoreCase("manager@bluemoon.vn")).thenReturn(Optional.of(managerUser));
        when(managerUser.getUserId()).thenReturn(2L);
        when(apartmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(apartment));
        when(apartment.getBuilding()).thenReturn(building);
        when(building.getBuildingId()).thenReturn(10L);
        if (status != null) {
            when(apartment.getStatus()).thenReturn(status);
        }
    }

    @Test
    void addApartmentResident_familyMemberWithoutAccountOrContract_shouldSucceedAndMarkApartmentOccupied() {
        stubManagerAndApartment(ApartmentStatus.VACANT);
        when(apartment.getApartmentId()).thenReturn(100L);
        when(residentWithoutAccount.getResidentId()).thenReturn(30L);
        when(residentWithoutAccount.getFullName()).thenReturn("Child Family Member");
        when(residentRepository.findById(30L)).thenReturn(Optional.of(residentWithoutAccount));
        when(apartmentResidentRepository.findByResidentResidentId(30L)).thenReturn(List.of());
        when(apartmentResidentRepository.save(any(ApartmentResident.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateApartmentResidentRequest request = new CreateApartmentResidentRequest(
                30L, null, RelationType.FAMILY_MEMBER, LocalDate.of(2026, 2, 1), null, null
        );

        ApartmentResidentResponse response = service.addApartmentResident(100L, request, "manager@bluemoon.vn");

        assertThat(response.relationType()).isEqualTo(RelationType.FAMILY_MEMBER);
        assertThat(response.residentStatus()).isEqualTo(ResidencyStatus.ACTIVE);
        assertThat(response.contractId()).isNull();
        verify(apartment).setStatus(ApartmentStatus.OCCUPIED);
    }

    @Test
    void addApartmentResident_overlappingResidencyForSameResident_shouldThrowConflict() {
        stubManagerAndApartment(null);
        when(residentWithoutAccount.getResidentId()).thenReturn(30L);
        when(residentRepository.findById(30L)).thenReturn(Optional.of(residentWithoutAccount));

        ApartmentResident existing = ApartmentResident.create(
                apartment, residentWithoutAccount, null, RelationType.TENANT,
                LocalDate.of(2026, 1, 1), null, ResidencyStatus.ACTIVE
        );
        when(apartmentResidentRepository.findByResidentResidentId(30L)).thenReturn(List.of(existing));

        CreateApartmentResidentRequest request = new CreateApartmentResidentRequest(
                30L, null, RelationType.FAMILY_MEMBER, LocalDate.of(2026, 3, 1), null, ResidencyStatus.ACTIVE
        );

        assertThatThrownBy(() -> service.addApartmentResident(100L, request, "manager@bluemoon.vn"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("overlapping residency");
    }

    @Test
    void addApartmentResident_invalidMoveOutDateOrStatusMismatch_shouldThrowBadRequest() {
        stubManagerAndApartment(null);

        CreateApartmentResidentRequest outBeforeIn = new CreateApartmentResidentRequest(
                30L, null, RelationType.TENANT, LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1), ResidencyStatus.MOVED_OUT
        );
        assertThatThrownBy(() -> service.addApartmentResident(100L, outBeforeIn, "manager@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class);

        CreateApartmentResidentRequest activeWithMoveOut = new CreateApartmentResidentRequest(
                30L, null, RelationType.TENANT, LocalDate.of(2026, 5, 1), LocalDate.of(2026, 6, 1), ResidencyStatus.ACTIVE
        );
        assertThatThrownBy(() -> service.addApartmentResident(100L, activeWithMoveOut, "manager@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class);

        CreateApartmentResidentRequest movedOutWithoutDate = new CreateApartmentResidentRequest(
                30L, null, RelationType.TENANT, LocalDate.of(2026, 5, 1), null, ResidencyStatus.MOVED_OUT
        );
        assertThatThrownBy(() -> service.addApartmentResident(100L, movedOutWithoutDate, "manager@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void addApartmentResident_tenantContractMismatchOrOutsideContractDates_shouldThrowBadRequest() {
        stubManagerAndApartment(null);
        when(residentWithoutAccount.getResidentId()).thenReturn(30L);
        when(residentRepository.findById(30L)).thenReturn(Optional.of(residentWithoutAccount));
        when(apartmentResidentRepository.findByResidentResidentId(30L)).thenReturn(List.of());

        Apartment otherApartment = mock(Apartment.class);
        when(otherApartment.getApartmentId()).thenReturn(999L);
        when(activeContract.getApartment()).thenReturn(otherApartment);
        when(contractRepository.findById(500L)).thenReturn(Optional.of(activeContract));

        CreateApartmentResidentRequest wrongAptContract = new CreateApartmentResidentRequest(
                30L, 500L, RelationType.TENANT, LocalDate.of(2026, 2, 1), null, ResidencyStatus.ACTIVE
        );
        assertThatThrownBy(() -> service.addApartmentResident(100L, wrongAptContract, "manager@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not belong");

        // Same apartment, matching tenant, but moveInDate before contract startDate
        when(apartment.getApartmentId()).thenReturn(100L);
        when(activeContract.getApartment()).thenReturn(apartment);
        when(activeContract.getTenantResident()).thenReturn(residentWithoutAccount);
        when(activeContract.getContractStatus()).thenReturn(ContractStatus.ACTIVE);
        when(activeContract.getStartDate()).thenReturn(LocalDate.of(2026, 3, 1));

        assertThatThrownBy(() -> service.addApartmentResident(100L, wrongAptContract, "manager@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("contract period");
    }

    @Test
    void moveOutResident_lastActiveResident_shouldMarkMovedOutAndSetApartmentVacant() {
        stubManagerAndApartment(ApartmentStatus.OCCUPIED);
        when(apartment.getApartmentId()).thenReturn(100L);
        when(residentWithoutAccount.getResidentId()).thenReturn(30L);
        when(residentWithoutAccount.getFullName()).thenReturn("Tenant One");

        ApartmentResident record = ApartmentResident.create(
                apartment, residentWithoutAccount, null, RelationType.TENANT,
                LocalDate.of(2026, 1, 1), null, ResidencyStatus.ACTIVE
        );
        when(apartmentResidentRepository.findById(77L)).thenReturn(Optional.of(record));
        when(apartmentResidentRepository.save(record)).thenReturn(record);
        when(apartmentResidentRepository.countByApartmentApartmentIdAndResidentStatus(100L, ResidencyStatus.ACTIVE))
                .thenReturn(0L);

        ApartmentResidentResponse response = service.moveOutResident(
                100L, 77L, new MoveOutResidentRequest(LocalDate.of(2026, 6, 30)), "manager@bluemoon.vn"
        );

        assertThat(response.residentStatus()).isEqualTo(ResidencyStatus.MOVED_OUT);
        assertThat(response.moveOutDate()).isEqualTo(LocalDate.of(2026, 6, 30));
        verify(apartment).setStatus(ApartmentStatus.VACANT);
    }

    @Test
    void addApartmentResident_unauthorizedManager_shouldThrowForbidden() {
        stubManagerAndApartment(null);
        doThrow(new ForbiddenException("Manager access required for building 10"))
                .when(accessControlService).requireBuildingManagerAccess(2L, 10L);

        CreateApartmentResidentRequest request = new CreateApartmentResidentRequest(
                30L, null, RelationType.OWNER, LocalDate.of(2026, 1, 1), null, ResidencyStatus.ACTIVE
        );

        assertThatThrownBy(() -> service.addApartmentResident(100L, request, "manager@bluemoon.vn"))
                .isInstanceOf(ForbiddenException.class);
    }
}
