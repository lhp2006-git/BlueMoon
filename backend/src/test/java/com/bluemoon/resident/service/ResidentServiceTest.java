package com.bluemoon.resident.service;

import com.bluemoon.apartment.mapper.ApartmentMapper;
import com.bluemoon.apartment.repository.ApartmentOwnershipRepository;
import com.bluemoon.apartment.repository.ApartmentResidentRepository;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.resident.dto.CreateResidentRequest;
import com.bluemoon.resident.dto.LinkResidentUserRequest;
import com.bluemoon.resident.dto.ResidentResponse;
import com.bluemoon.resident.dto.UpdateResidentRequest;
import com.bluemoon.resident.entity.Resident;
import com.bluemoon.resident.entity.ResidentStatus;
import com.bluemoon.resident.mapper.ResidentMapper;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResidentServiceTest {

    @Mock private ResidentRepository residentRepository;
    @Mock private UserRepository userRepository;
    @Mock private ApartmentOwnershipRepository ownershipRepository;
    @Mock private ApartmentResidentRepository apartmentResidentRepository;
    @Mock private AccessControlService accessControlService;

    private ResidentService residentService;

    @BeforeEach
    void setUp() {
        residentService = new ResidentService(
                residentRepository,
                userRepository,
                ownershipRepository,
                apartmentResidentRepository,
                accessControlService,
                new ResidentMapper(),
                new ApartmentMapper()
        );
    }

    @Test
    void createResident_withoutUserAccount_shouldSucceed() {
        CreateResidentRequest request = new CreateResidentRequest(
                null, "Nguyen Van B", "0901234567", "b@bluemoon.vn", LocalDate.of(1995, 5, 20)
        );
        when(userRepository.findByEmailIgnoreCase("admin@bluemoon.vn")).thenReturn(Optional.of(mock(User.class)));
        when(residentRepository.save(any(Resident.class))).thenAnswer(inv -> inv.getArgument(0));

        ResidentResponse response = residentService.createResident(request, "admin@bluemoon.vn");

        assertThat(response.userId()).isNull();
        assertThat(response.fullName()).isEqualTo("Nguyen Van B");
        assertThat(response.status()).isEqualTo(ResidentStatus.ACTIVE);
    }

    @Test
    void createResident_withAlreadyLinkedUser_shouldThrowConflict() {
        User actor = mock(User.class);
        when(actor.getUserId()).thenReturn(1L);
        when(userRepository.findByEmailIgnoreCase("admin@bluemoon.vn")).thenReturn(Optional.of(actor));
        when(accessControlService.isAdmin(1L)).thenReturn(true);
        User user = mock(User.class);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(residentRepository.existsByUserUserId(10L)).thenReturn(true);

        CreateResidentRequest request = new CreateResidentRequest(
                10L, "Nguyen Van C", "0901234567", null, LocalDate.of(1990, 1, 1)
        );

        assertThatThrownBy(() -> residentService.createResident(request, "admin@bluemoon.vn"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already linked");
    }

    @Test
    void createResident_withInvalidDateOfBirth_shouldThrowBadRequest() {
        CreateResidentRequest tooOld = new CreateResidentRequest(
                null, "Too Old", null, null, LocalDate.of(1899, 12, 31)
        );
        assertThatThrownBy(() -> residentService.createResident(tooOld, "admin@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class);

        CreateResidentRequest future = new CreateResidentRequest(
                null, "Future", null, null, LocalDate.now().plusDays(1)
        );
        assertThatThrownBy(() -> residentService.createResident(future, "admin@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void linkUser_whenUserLinkedToAnotherResident_shouldThrowConflict() {
        Resident resident = Resident.create(null, "Tenant A", null, null, null);
        User user = mock(User.class);
        User actor = mock(User.class);
        when(actor.getUserId()).thenReturn(1L);
        when(userRepository.findByEmailIgnoreCase("admin@bluemoon.vn")).thenReturn(Optional.of(actor));
        when(accessControlService.isAdmin(1L)).thenReturn(true);
        when(residentRepository.findById(5L)).thenReturn(Optional.of(resident));
        when(userRepository.findById(20L)).thenReturn(Optional.of(user));
        when(residentRepository.existsByUserUserIdAndResidentIdNot(20L, 5L)).thenReturn(true);

        assertThatThrownBy(() -> residentService.linkUser(5L, new LinkResidentUserRequest(20L), "admin@bluemoon.vn"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void updateResident_validUpdateAndStatusChange_shouldSucceed() {
        Resident resident = Resident.create(null, "Old Name", "0900000001", null, LocalDate.of(1992, 3, 10));
        User user = mock(User.class);
        when(user.getUserId()).thenReturn(15L);
        User actor = mock(User.class);
        when(actor.getUserId()).thenReturn(1L);
        when(userRepository.findByEmailIgnoreCase("admin@bluemoon.vn")).thenReturn(Optional.of(actor));
        when(accessControlService.isAdmin(1L)).thenReturn(true);
        when(residentRepository.findById(5L)).thenReturn(Optional.of(resident));
        when(userRepository.findById(15L)).thenReturn(Optional.of(user));
        when(residentRepository.existsByUserUserIdAndResidentIdNot(15L, 5L)).thenReturn(false);
        when(accessControlService.canManageResident(1L, 5L)).thenReturn(true);
        when(residentRepository.save(any(Resident.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateResidentRequest request = new UpdateResidentRequest(
                15L, "New Name", "0912345678", "new@bluemoon.vn", LocalDate.of(1992, 3, 10), ResidentStatus.INACTIVE
        );

        ResidentResponse response = residentService.updateResident(5L, request, "admin@bluemoon.vn");

        assertThat(response.userId()).isEqualTo(15L);
        assertThat(response.fullName()).isEqualTo("New Name");
        assertThat(response.status()).isEqualTo(ResidentStatus.INACTIVE);
    }

    @Test
    void getResident_nonStaffViewingAnotherResident_shouldThrowForbidden() {
        User otherUser = mock(User.class);
        when(otherUser.getUserId()).thenReturn(99L);
        Resident target = Resident.create(otherUser, "Other Person", null, null, null);

        User actor = mock(User.class);
        when(actor.getUserId()).thenReturn(3L);

        when(residentRepository.findById(7L)).thenReturn(Optional.of(target));
        when(userRepository.findByEmailIgnoreCase("resident@bluemoon.vn")).thenReturn(Optional.of(actor));
        when(accessControlService.isStaff(3L)).thenReturn(false);

        assertThatThrownBy(() -> residentService.getResident(7L, "resident@bluemoon.vn"))
                .isInstanceOf(ForbiddenException.class);
    }
}
