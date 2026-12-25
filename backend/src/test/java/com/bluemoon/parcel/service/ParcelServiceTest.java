package com.bluemoon.parcel.service;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.building.entity.Building;
import com.bluemoon.building.repository.BuildingUserRoleRepository;
import com.bluemoon.common.exception.*;
import com.bluemoon.parcel.dto.*;
import com.bluemoon.parcel.entity.*;
import com.bluemoon.parcel.repository.*;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import com.bluemoon.user.repository.UserRoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ParcelServiceTest {
    private final ParcelRepository parcels = mock(ParcelRepository.class);
    private final ParcelEventRepository events = mock(ParcelEventRepository.class);
    private final ApartmentRepository apartments = mock(ApartmentRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final UserRoleRepository roles = mock(UserRoleRepository.class);
    private final BuildingUserRoleRepository assignments = mock(BuildingUserRoleRepository.class);
    private final AccessControlService access = mock(AccessControlService.class);
    private final Apartment apartment = mock(Apartment.class);
    private final Building building = mock(Building.class);
    private final User user = mock(User.class);
    private ParcelService service;

    @BeforeEach
    void setup() {
        service = new ParcelService(parcels, events, apartments, users, roles, assignments, access);
        when(users.findByEmailIgnoreCase("staff")).thenReturn(Optional.of(user));
        when(user.getUserId()).thenReturn(7L);
        when(apartments.findById(10L)).thenReturn(Optional.of(apartment));
        when(apartment.getApartmentId()).thenReturn(10L);
        when(apartment.getBuilding()).thenReturn(building);
        when(building.getBuildingId()).thenReturn(20L);
    }

    private void assigned() {
        when(roles.existsByIdUserIdAndRoleRoleCode(7L, "MANAGER")).thenReturn(true);
        when(assignments.existsByIdBuildingIdAndIdUserIdAndRoleRoleCode(20L, 7L, "MANAGER")).thenReturn(true);
    }

    private Parcel parcel() {
        Parcel p = new Parcel(apartment, null, "Carrier", "ABC", 7L, Instant.now());
        ReflectionTestUtils.setField(p, "id", 30L);
        return p;
    }

    @Test
    void createsParcelAndReceiptEvent() {
        assigned();
        when(parcels.saveAndFlush(any(Parcel.class))).thenAnswer(inv -> {
            Parcel p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 30L);
            return p;
        });
        var result = service.create(new CreateParcelRequest(10L, null, " Carrier ", " abc "), "staff");
        assertThat(result.status()).isEqualTo(ParcelStatus.RECEIVED);
        assertThat(result.trackingCode()).isEqualTo("ABC");
        verify(events).save(argThat(e -> e.getEventType().equals("RECEIVED") && e.getActorUserId().equals(7L)));
    }

    @Test
    void missingApartmentIsRejected() {
        when(apartments.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(new CreateParcelRequest(99L, null, null, null), "staff"))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(parcels, never()).saveAndFlush(any());
    }

    @Test
    void staffWithoutBuildingAssignmentCannotCreate() {
        when(roles.existsByIdUserIdAndRoleRoleCode(7L, "MANAGER")).thenReturn(true);
        assertThatThrownBy(() -> service.create(new CreateParcelRequest(10L, null, null, null), "staff"))
                .isInstanceOf(ForbiddenException.class);
        verify(parcels, never()).saveAndFlush(any());
    }

    @Test
    void recipientMustBelongToApartment() {
        assigned();
        assertThatThrownBy(() -> service.create(new CreateParcelRequest(10L, 99L, null, null), "staff"))
                .isInstanceOf(BadRequestException.class);
        verify(parcels, never()).saveAndFlush(any());
    }

    @Test
    void residentCannotReadAnotherApartment() {
        when(parcels.findById(30L)).thenReturn(Optional.of(parcel()));
        when(roles.existsByIdUserIdAndRoleRoleCode(7L, "RESIDENT")).thenReturn(true);
        when(parcels.currentApartmentIds(7L)).thenReturn(List.of(11L));
        assertThatThrownBy(() -> service.get(30L, "staff")).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void handoverIsRecordedOnce() {
        assigned();
        Parcel p = parcel();
        p.transition(ParcelStatus.READY_FOR_PICKUP, 7L, Instant.now());
        when(parcels.findForUpdate(30L)).thenReturn(Optional.of(p));
        var result = service.handover(30L, "staff");
        assertThat(result.handedOverBy()).isEqualTo(7L);
        assertThat(result.handedOverAt()).isNotNull();
        assertThatThrownBy(() -> service.handover(30L, "staff")).isInstanceOf(ConflictException.class);
        verify(events, times(1)).save(argThat(e -> e.getEventType().equals("HANDED_OVER")));
    }

    @Test
    void invalidTransitionAndStatusEndpointHandoverAreRejected() {
        assigned();
        when(parcels.findForUpdate(30L)).thenReturn(Optional.of(parcel()));
        assertThatThrownBy(() -> service.handover(30L, "staff")).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.changeStatus(30L,
                new ChangeParcelStatusRequest(ParcelStatus.HANDED_OVER, null), "staff"))
                .isInstanceOf(BadRequestException.class);
        verify(events, never()).save(any());
    }

    @Test
    void exceptionRequiresReasonAndReturnIsTerminal() {
        assigned();
        Parcel p = parcel();
        when(parcels.findForUpdate(30L)).thenReturn(Optional.of(p));
        assertThatThrownBy(() -> service.changeStatus(30L,
                new ChangeParcelStatusRequest(ParcelStatus.EXCEPTION, null), "staff"))
                .isInstanceOf(BadRequestException.class);
        service.changeStatus(30L, new ChangeParcelStatusRequest(ParcelStatus.RETURNED, ParcelReason.UNCLAIMED), "staff");
        assertThatThrownBy(() -> service.changeStatus(30L,
                new ChangeParcelStatusRequest(ParcelStatus.READY_FOR_PICKUP, null), "staff"))
                .isInstanceOf(ConflictException.class);
    }
}
