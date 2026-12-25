package com.bluemoon.facility.service;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.building.entity.Building;
import com.bluemoon.building.repository.BuildingUserRoleRepository;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.facility.dto.CreateFacilityBookingRequest;
import com.bluemoon.facility.dto.FacilityBookingResponse;
import com.bluemoon.facility.entity.BookingStatus;
import com.bluemoon.facility.entity.Facility;
import com.bluemoon.facility.entity.FacilityBooking;
import com.bluemoon.facility.entity.FacilityStatus;
import com.bluemoon.facility.mapper.FacilityMapper;
import com.bluemoon.facility.repository.FacilityBookingRepository;
import com.bluemoon.facility.repository.FacilityRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FacilityBookingServiceTest {

    @Mock
    private FacilityBookingRepository facilityBookingRepository;
    @Mock
    private FacilityRepository facilityRepository;
    @Mock
    private ApartmentRepository apartmentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BuildingUserRoleRepository buildingUserRoleRepository;
    @Mock
    private AccessControlService accessControlService;

    private FacilityBookingService service;
    private User user;
    private Building building;
    private Apartment apartment;
    private Facility facility;

    @BeforeEach
    void setUp() {
        service = new FacilityBookingService(
                facilityBookingRepository,
                facilityRepository,
                apartmentRepository,
                userRepository,
                buildingUserRoleRepository,
                accessControlService,
                new FacilityMapper()
        );

        user = mock(User.class);
        when(user.getUserId()).thenReturn(10L);
        when(user.getFullName()).thenReturn("Nguyen Van A");
        when(userRepository.findByEmailIgnoreCase("resident@bluemoon.vn")).thenReturn(Optional.of(user));

        building = mock(Building.class);
        when(building.getBuildingId()).thenReturn(1L);

        apartment = mock(Apartment.class);
        when(apartment.getApartmentId()).thenReturn(100L);
        when(apartment.getApartmentCode()).thenReturn("A101");
        when(apartment.getBuilding()).thenReturn(building);

        facility = Facility.create(building, "Community Room", "Desc", "Floor 1", 20, true);
    }

    @Test
    void createBooking_validRequest_returnsPendingBooking() {
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        Instant end = start.plus(2, ChronoUnit.HOURS);
        CreateFacilityBookingRequest req = new CreateFacilityBookingRequest(1L, 100L, start, end, 10, "Meeting");

        when(facilityRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(facility));
        when(apartmentRepository.findById(100L)).thenReturn(Optional.of(apartment));
        when(facilityBookingRepository.existsOverlappingBooking(any(), eq(start), eq(end), anyCollection()))
                .thenReturn(false);
        when(facilityBookingRepository.save(any(FacilityBooking.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        FacilityBookingResponse res = service.createBooking("resident@bluemoon.vn", req);
        assertEquals(BookingStatus.PENDING, res.status());
        assertEquals(10, res.attendeeCount());
    }

    @Test
    void createBooking_overlappingSlot_throwsConflictException() {
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        Instant end = start.plus(2, ChronoUnit.HOURS);
        CreateFacilityBookingRequest req = new CreateFacilityBookingRequest(1L, 100L, start, end, 5, "Party");

        when(facilityRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(facility));
        when(apartmentRepository.findById(100L)).thenReturn(Optional.of(apartment));
        when(facilityBookingRepository.existsOverlappingBooking(any(), eq(start), eq(end), anyCollection()))
                .thenReturn(true);

        assertThrows(ConflictException.class, () -> service.createBooking("resident@bluemoon.vn", req));
    }

    @Test
    void createBooking_exceedsCapacity_throwsBadRequestException() {
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        Instant end = start.plus(2, ChronoUnit.HOURS);
        CreateFacilityBookingRequest req = new CreateFacilityBookingRequest(1L, 100L, start, end, 25, "Big Event");

        when(facilityRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(facility));

        assertThrows(BadRequestException.class, () -> service.createBooking("resident@bluemoon.vn", req));
    }

    @Test
    void createBooking_inactiveFacility_throwsBadRequestException() {
        facility.setStatus(FacilityStatus.MAINTENANCE);
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        Instant end = start.plus(2, ChronoUnit.HOURS);
        CreateFacilityBookingRequest req = new CreateFacilityBookingRequest(1L, 100L, start, end, 5, "Meeting");

        when(facilityRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(facility));

        assertThrows(BadRequestException.class, () -> service.createBooking("resident@bluemoon.vn", req));
    }

    @Test
    void createBooking_unauthorizedApartment_throwsForbiddenException() {
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        Instant end = start.plus(2, ChronoUnit.HOURS);
        CreateFacilityBookingRequest req = new CreateFacilityBookingRequest(1L, 100L, start, end, 5, "Meeting");

        when(facilityRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(facility));
        when(apartmentRepository.findById(100L)).thenReturn(Optional.of(apartment));
        doThrow(new ForbiddenException("Denied")).when(accessControlService).requireApartmentAccess(10L, 100L);

        assertThrows(ForbiddenException.class, () -> service.createBooking("resident@bluemoon.vn", req));
    }
}
