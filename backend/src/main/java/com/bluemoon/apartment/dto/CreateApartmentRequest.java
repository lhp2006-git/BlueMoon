package com.bluemoon.apartment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateApartmentRequest(
        @NotNull(message = "Building ID is required")
        Long buildingId,

        @NotBlank(message = "Apartment code must not be blank")
        @Size(max = 30, message = "Apartment code must not exceed 30 characters")
        @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9_-]*$", message = "Apartment code format is invalid")
        String apartmentCode,

        @NotNull(message = "Floor number is required")
        @Min(value = 1, message = "Floor number must be at least 1")
        Integer floorNumber,

        @NotNull(message = "Area is required")
        @DecimalMin(value = "0.01", message = "Area must be greater than 0")
        BigDecimal areaM2,

        @NotNull(message = "Bedroom count is required")
        @Min(value = 0, message = "Bedroom count cannot be negative")
        Integer bedroomCount
) {
}
