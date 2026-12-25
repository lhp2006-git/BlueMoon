package com.bluemoon.apartment.dto;

import com.bluemoon.apartment.entity.ApartmentStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateApartmentStatusRequest(
        @NotNull(message = "Apartment status is required")
        ApartmentStatus status
) {
}
