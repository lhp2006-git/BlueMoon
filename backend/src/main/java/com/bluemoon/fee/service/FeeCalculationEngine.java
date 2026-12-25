package com.bluemoon.fee.service;

import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.fee.entity.FeeCalculationMethod;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

/**
 * Authoritative backend fee calculation engine.
 * Applies a single unified rounding rule (scale = 2, RoundingMode.HALF_UP)
 * matching PostgreSQL ROUND(quantity * unit_price, 2).
 */
@Component
public class FeeCalculationEngine {

    public static final int MONETARY_SCALE = 2;
    public static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;

    public record CalculatedLine(BigDecimal quantity, BigDecimal unitPrice, BigDecimal amount) {
    }

    public CalculatedLine calculate(
            FeeCalculationMethod method,
            BigDecimal unitPrice,
            BigDecimal apartmentAreaM2,
            long activeResidentCount,
            BigDecimal meteredUsage,
            BigDecimal previousReading,
            BigDecimal currentReading
    ) {
        if (method == null) {
            throw new BadRequestException("Calculation method is required");
        }
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Unit price cannot be negative");
        }

        BigDecimal normalizedUnitPrice = scale(unitPrice);
        BigDecimal quantity = resolveQuantity(
                method, apartmentAreaM2, activeResidentCount, meteredUsage, previousReading, currentReading
        );
        BigDecimal amount = scale(quantity.multiply(normalizedUnitPrice));
        return new CalculatedLine(quantity, normalizedUnitPrice, amount);
    }

    public BigDecimal resolveQuantity(
            FeeCalculationMethod method,
            BigDecimal apartmentAreaM2,
            long activeResidentCount,
            BigDecimal meteredUsage,
            BigDecimal previousReading,
            BigDecimal currentReading
    ) {
        return switch (method) {
            case FIXED -> scale(BigDecimal.ONE);
            case PER_AREA -> {
                if (apartmentAreaM2 == null || apartmentAreaM2.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BadRequestException("Apartment area must be positive for PER_AREA fee calculation");
                }
                yield scale(apartmentAreaM2);
            }
            case PER_PERSON -> {
                if (activeResidentCount < 0) {
                    throw new BadRequestException("Active resident count cannot be negative");
                }
                yield scale(BigDecimal.valueOf(activeResidentCount));
            }
            case METERED -> resolveMeteredQuantity(meteredUsage, previousReading, currentReading);
        };
    }

    private BigDecimal resolveMeteredQuantity(
            BigDecimal meteredUsage,
            BigDecimal previousReading,
            BigDecimal currentReading
    ) {
        if (previousReading != null || currentReading != null) {
            if (previousReading == null || currentReading == null) {
                throw new BadRequestException("Both previousReading and currentReading are required when using meter readings");
            }
            if (previousReading.compareTo(BigDecimal.ZERO) < 0 || currentReading.compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException("Meter readings cannot be negative");
            }
            if (currentReading.compareTo(previousReading) < 0) {
                throw new BadRequestException("Current meter reading must not be less than previous reading");
            }
            return scale(currentReading.subtract(previousReading));
        }
        if (meteredUsage == null || meteredUsage.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Valid non-negative usage quantity is required for METERED fee calculation");
        }
        return scale(meteredUsage);
    }

    public BigDecimal sumAmounts(Collection<BigDecimal> amounts) {
        BigDecimal sum = BigDecimal.ZERO;
        if (amounts != null) {
            for (BigDecimal amount : amounts) {
                if (amount != null) {
                    sum = sum.add(amount);
                }
            }
        }
        return scale(sum);
    }

    public BigDecimal scale(BigDecimal value) {
        return value.setScale(MONETARY_SCALE, ROUNDING_MODE);
    }
}
