package com.bluemoon.fee.service;

import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.fee.entity.FeeCalculationMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FeeCalculationEngineTest {

    private FeeCalculationEngine engine;

    @BeforeEach
    void setUp() {
        engine = new FeeCalculationEngine();
    }

    @Test
    void fixedFee_alwaysUsesQuantityOneRegardlessOfClientUsage() {
        FeeCalculationEngine.CalculatedLine line = engine.calculate(
                FeeCalculationMethod.FIXED,
                new BigDecimal("150000"),
                new BigDecimal("75.50"),
                3L,
                new BigDecimal("999.00"),
                null,
                null
        );

        assertThat(line.quantity()).isEqualByComparingTo("1.00");
        assertThat(line.unitPrice()).isEqualByComparingTo("150000.00");
        assertThat(line.amount()).isEqualByComparingTo("150000.00");
    }

    @Test
    void perAreaFee_usesApartmentAreaAndRoundsHalfUp() {
        FeeCalculationEngine.CalculatedLine line = engine.calculate(
                FeeCalculationMethod.PER_AREA,
                new BigDecimal("12345.675"),
                new BigDecimal("75.55"),
                2L,
                null,
                null,
                null
        );

        // unitPrice scaled HALF_UP -> 12345.68; 75.55 * 12345.68 = 932716.124 -> 932716.12
        assertThat(line.quantity()).isEqualByComparingTo("75.55");
        assertThat(line.unitPrice()).isEqualByComparingTo("12345.68");
        assertThat(line.amount()).isEqualByComparingTo("932716.12");
    }

    @Test
    void perPersonFee_usesActiveResidentCountIncludingZero() {
        FeeCalculationEngine.CalculatedLine threeResidents = engine.calculate(
                FeeCalculationMethod.PER_PERSON,
                new BigDecimal("35000.00"),
                new BigDecimal("60.00"),
                3L,
                null,
                null,
                null
        );
        assertThat(threeResidents.quantity()).isEqualByComparingTo("3.00");
        assertThat(threeResidents.amount()).isEqualByComparingTo("105000.00");

        FeeCalculationEngine.CalculatedLine zeroResidents = engine.calculate(
                FeeCalculationMethod.PER_PERSON,
                new BigDecimal("35000.00"),
                new BigDecimal("60.00"),
                0L,
                null,
                null,
                null
        );
        assertThat(zeroResidents.quantity()).isEqualByComparingTo("0.00");
        assertThat(zeroResidents.amount()).isEqualByComparingTo("0.00");
    }

    @Test
    void meteredFee_supportsDirectUsageAndMeterReadings() {
        FeeCalculationEngine.CalculatedLine fromUsage = engine.calculate(
                FeeCalculationMethod.METERED,
                new BigDecimal("3200.55"),
                new BigDecimal("70.00"),
                2L,
                new BigDecimal("12.345"),
                null,
                null
        );
        // 12.345 scaled HALF_UP -> 12.35; 12.35 * 3200.55 = 39526.7925 -> 39526.79
        assertThat(fromUsage.quantity()).isEqualByComparingTo("12.35");
        assertThat(fromUsage.amount()).isEqualByComparingTo("39526.79");

        FeeCalculationEngine.CalculatedLine fromReadings = engine.calculate(
                FeeCalculationMethod.METERED,
                new BigDecimal("15000.00"),
                new BigDecimal("70.00"),
                2L,
                null,
                new BigDecimal("120.50"),
                new BigDecimal("155.75")
        );
        assertThat(fromReadings.quantity()).isEqualByComparingTo("35.25");
        assertThat(fromReadings.amount()).isEqualByComparingTo("528750.00");
    }

    @Test
    void invalidInputs_throwBadRequestException() {
        assertThatThrownBy(() -> engine.calculate(
                FeeCalculationMethod.METERED,
                new BigDecimal("1000.00"),
                new BigDecimal("50.00"),
                1L,
                null,
                new BigDecimal("200.00"),
                new BigDecimal("150.00")
        )).isInstanceOf(BadRequestException.class)
                .hasMessageContaining("less than previous");

        assertThatThrownBy(() -> engine.calculate(
                FeeCalculationMethod.METERED,
                new BigDecimal("1000.00"),
                new BigDecimal("50.00"),
                1L,
                null,
                null,
                null
        )).isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> engine.calculate(
                FeeCalculationMethod.PER_AREA,
                new BigDecimal("1000.00"),
                BigDecimal.ZERO,
                1L,
                null,
                null,
                null
        )).isInstanceOf(BadRequestException.class);
    }

    @Test
    void sumAmounts_sumsAndScalesConsistently() {
        BigDecimal total = engine.sumAmounts(List.of(
                new BigDecimal("150000.00"),
                new BigDecimal("932716.12"),
                new BigDecimal("39526.79")
        ));
        assertThat(total).isEqualByComparingTo("1122242.91");
    }
}
