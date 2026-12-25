package com.bluemoon.common.validation;

import com.bluemoon.apartment.dto.CreateApartmentRequest;
import com.bluemoon.apartment.dto.CreateOwnershipRequest;
import com.bluemoon.fee.dto.CreateFeeTypeRequest;
import com.bluemoon.fee.entity.FeeCalculationMethod;
import com.bluemoon.invoice.dto.CreateInvoiceRequest;
import com.bluemoon.payment.dto.CreatePaymentOrderRequest;
import com.bluemoon.payment.entity.PaymentMethod;
import com.bluemoon.user.dto.CreateUserRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DtoValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void init() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void close() {
        validatorFactory.close();
    }

    @Test
    void createUserRequest_withInvalidEmailAndShortPassword_shouldFailValidation() {
        CreateUserRequest request = new CreateUserRequest("invalid-email", "123", " ", "abc");

        Set<ConstraintViolation<CreateUserRequest>> violations = validator.validate(request);

        assertThat(violations).hasSize(4);
    }

    @Test
    void createApartmentAndOwnershipRequest_withInvalidNumbers_shouldFailValidation() {
        CreateApartmentRequest badApt = new CreateApartmentRequest(
                1L, "A101", 0, new BigDecimal("0.00"), -1);
        assertThat(validator.validate(badApt)).hasSize(3);

        CreateOwnershipRequest badShare = new CreateOwnershipRequest(
                1L, 2L, new BigDecimal("120.00"), LocalDate.of(2026, 1, 1), null);
        assertThat(validator.validate(badShare))
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactly("ownershipShare");
    }

    @Test
    void createFeeInvoiceAndPayment_withInvalidFields_shouldFailValidation() {
        CreateFeeTypeRequest badFee = new CreateFeeTypeRequest(
                null, "Fee", null, FeeCalculationMethod.FIXED, new BigDecimal("-500.00"), LocalDate.of(2026, 1, 1), null);
        assertThat(validator.validate(badFee)).hasSize(1);

        CreateInvoiceRequest emptyDetails = new CreateInvoiceRequest(
                1L, "INV-1", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15), null, List.of());
        assertThat(validator.validate(emptyDetails))
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactly("details");

        CreatePaymentOrderRequest badOrder = new CreatePaymentOrderRequest(
                1L, new BigDecimal("0.00"), PaymentMethod.VNPAY, " ");
        assertThat(validator.validate(badOrder)).hasSize(2);
    }
}
