package com.bluemoon.facility.entity;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.common.entity.AuditableEntity;
import com.bluemoon.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "facility_bookings")
public class FacilityBooking extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "booking_id")
    private Long bookingId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "facility_id", nullable = false)
    private Facility facility;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booked_by_user_id", nullable = false)
    private User bookedByUser;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Column(name = "attendee_count", nullable = false)
    private Integer attendeeCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BookingStatus status = BookingStatus.PENDING;

    @Column(name = "purpose", length = 500)
    private String purpose;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by_user_id")
    private User approvedByUser;

    @Column(name = "approved_at")
    private Instant approvedAt;

    protected FacilityBooking() {
    }

    public static FacilityBooking create(
            Facility facility,
            Apartment apartment,
            User bookedByUser,
            Instant startTime,
            Instant endTime,
            Integer attendeeCount,
            String purpose,
            BookingStatus initialStatus
    ) {
        FacilityBooking booking = new FacilityBooking();
        booking.facility = facility;
        booking.apartment = apartment;
        booking.bookedByUser = bookedByUser;
        booking.startTime = startTime;
        booking.endTime = endTime;
        booking.attendeeCount = attendeeCount;
        booking.purpose = purpose;
        booking.status = initialStatus;
        return booking;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public Facility getFacility() {
        return facility;
    }

    public Apartment getApartment() {
        return apartment;
    }

    public User getBookedByUser() {
        return bookedByUser;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public Integer getAttendeeCount() {
        return attendeeCount;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public String getPurpose() {
        return purpose;
    }

    public User getApprovedByUser() {
        return approvedByUser;
    }

    public void setApprovedByUser(User approvedByUser) {
        this.approvedByUser = approvedByUser;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(Instant approvedAt) {
        this.approvedAt = approvedAt;
    }
}
