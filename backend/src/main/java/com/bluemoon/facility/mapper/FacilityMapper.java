package com.bluemoon.facility.mapper;

import com.bluemoon.facility.dto.FacilityAvailabilitySlotResponse;
import com.bluemoon.facility.dto.FacilityBookingResponse;
import com.bluemoon.facility.dto.FacilityResponse;
import com.bluemoon.facility.entity.Facility;
import com.bluemoon.facility.entity.FacilityBooking;
import org.springframework.stereotype.Component;

@Component
public class FacilityMapper {

    public FacilityResponse toResponse(Facility facility) {
        return new FacilityResponse(
                facility.getFacilityId(),
                facility.getBuilding() != null ? facility.getBuilding().getBuildingId() : null,
                facility.getBuilding() != null ? facility.getBuilding().getBuildingName() : null,
                facility.getName(),
                facility.getDescription(),
                facility.getLocation(),
                facility.getCapacity(),
                facility.isBookingRequired(),
                facility.getStatus(),
                facility.getCreatedAt(),
                facility.getUpdatedAt()
        );
    }

    public FacilityBookingResponse toBookingResponse(FacilityBooking booking) {
        return new FacilityBookingResponse(
                booking.getBookingId(),
                booking.getFacility().getFacilityId(),
                booking.getFacility().getName(),
                booking.getApartment().getApartmentId(),
                booking.getApartment().getApartmentCode(),
                booking.getBookedByUser().getUserId(),
                booking.getBookedByUser().getFullName(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getAttendeeCount(),
                booking.getStatus(),
                booking.getPurpose(),
                booking.getApprovedByUser() != null ? booking.getApprovedByUser().getUserId() : null,
                booking.getApprovedAt(),
                booking.getCreatedAt()
        );
    }

    public FacilityAvailabilitySlotResponse toAvailabilitySlot(FacilityBooking booking) {
        return new FacilityAvailabilitySlotResponse(
                booking.getBookingId(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getStatus()
        );
    }
}
