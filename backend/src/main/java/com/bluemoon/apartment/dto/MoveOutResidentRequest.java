package com.bluemoon.apartment.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record MoveOutResidentRequest(
        @NotNull(message = "Move-out date is required")
        LocalDate moveOutDate
) {
}
