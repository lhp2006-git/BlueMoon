package com.bluemoon.apartment.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OwnershipResponse(
        Long ownershipId,
        Long apartmentId,
        Long residentId,
        BigDecimal ownershipShare,
        LocalDate validFrom,
        LocalDate validTo
) {
}
