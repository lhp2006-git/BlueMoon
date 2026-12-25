package com.bluemoon.parcel.dto;

import jakarta.validation.constraints.*;

public record CreateParcelRequest(
        @NotNull @Positive Long apartmentId,
        @Positive Long recipientResidentId,
        @Size(max = 80) String carrier,
        @Size(max = 100) String trackingCode
) {}
