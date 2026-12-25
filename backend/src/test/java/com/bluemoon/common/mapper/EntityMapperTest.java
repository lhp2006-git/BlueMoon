package com.bluemoon.common.mapper;

import com.bluemoon.apartment.dto.ApartmentResponse;
import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ApartmentStatus;
import com.bluemoon.apartment.mapper.ApartmentMapper;
import com.bluemoon.building.dto.BuildingResponse;
import com.bluemoon.building.entity.Building;
import com.bluemoon.building.entity.BuildingStatus;
import com.bluemoon.building.mapper.BuildingMapper;
import com.bluemoon.fee.dto.FeeTypeResponse;
import com.bluemoon.fee.entity.FeeCalculationMethod;
import com.bluemoon.fee.entity.FeeType;
import com.bluemoon.fee.mapper.FeeTypeMapper;
import com.bluemoon.invoice.dto.InvoiceResponse;
import com.bluemoon.invoice.entity.Invoice;
import com.bluemoon.invoice.entity.InvoiceDetail;
import com.bluemoon.invoice.entity.InvoiceStatus;
import com.bluemoon.invoice.mapper.InvoiceMapper;
import com.bluemoon.payment.dto.PaymentOrderResponse;
import com.bluemoon.payment.entity.PaymentMethod;
import com.bluemoon.payment.entity.PaymentOrder;
import com.bluemoon.payment.entity.PaymentOrderStatus;
import com.bluemoon.payment.mapper.PaymentMapper;
import com.bluemoon.resident.dto.ResidentResponse;
import com.bluemoon.resident.entity.Resident;
import com.bluemoon.resident.entity.ResidentStatus;
import com.bluemoon.resident.mapper.ResidentMapper;
import com.bluemoon.user.dto.UserResponse;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.entity.UserStatus;
import com.bluemoon.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EntityMapperTest {

    @Mock
    private User user;
    @Mock
    private Building building;
    @Mock
    private Apartment apartment;
    @Mock
    private Resident resident;
    @Mock
    private FeeType feeType;
    @Mock
    private Invoice invoice;
    @Mock
    private InvoiceDetail invoiceDetail;
    @Mock
    private PaymentOrder paymentOrder;

    @Test
    void userMapper_shouldMapPublicFieldsWithoutPasswordHash() {
        when(user.getUserId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("admin@bluemoon.vn");
        when(user.getFullName()).thenReturn("Nguyen Admin");
        when(user.getPhone()).thenReturn("0901234567");
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);

        UserResponse response = new UserMapper().toResponse(user);

        assertThat(response.userId()).isEqualTo(1L);
        assertThat(response.email()).isEqualTo("admin@bluemoon.vn");
        assertThat(response.status()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void buildingAndApartmentMappers_shouldMapCorrectly() {
        when(building.getBuildingId()).thenReturn(10L);
        when(building.getBuildingCode()).thenReturn("BM-A");
        when(building.getBuildingName()).thenReturn("BlueMoon Tower A");
        when(building.getAddress()).thenReturn("123 Nguyen Trai");
        when(building.getStatus()).thenReturn(BuildingStatus.ACTIVE);

        BuildingResponse bResp = new BuildingMapper().toResponse(building);
        assertThat(bResp.buildingId()).isEqualTo(10L);
        assertThat(bResp.buildingCode()).isEqualTo("BM-A");

        when(apartment.getApartmentId()).thenReturn(100L);
        when(apartment.getBuilding()).thenReturn(building);
        when(apartment.getApartmentCode()).thenReturn("A101");
        when(apartment.getFloorNumber()).thenReturn(1);
        when(apartment.getAreaM2()).thenReturn(new BigDecimal("75.50"));
        when(apartment.getBedroomCount()).thenReturn(2);
        when(apartment.getStatus()).thenReturn(ApartmentStatus.OCCUPIED);

        ApartmentResponse aResp = new ApartmentMapper().toResponse(apartment);
        assertThat(aResp.buildingId()).isEqualTo(10L);
        assertThat(aResp.areaM2()).isEqualByComparingTo("75.50");
    }

    @Test
    void residentAndFeeTypeMappers_shouldHandleNullOptionalRelations() {
        when(resident.getResidentId()).thenReturn(5L);
        when(resident.getUser()).thenReturn(null);
        when(resident.getFullName()).thenReturn("Standalone Resident");
        when(resident.getStatus()).thenReturn(ResidentStatus.ACTIVE);

        ResidentResponse rResp = new ResidentMapper().toResponse(resident);
        assertThat(rResp.userId()).isNull();
        assertThat(rResp.fullName()).isEqualTo("Standalone Resident");

        when(feeType.getFeeTypeId()).thenReturn(20L);
        when(feeType.getBuilding()).thenReturn(null);
        when(feeType.getFeeName()).thenReturn("Parking Fee");
        when(feeType.getCalculationMethod()).thenReturn(FeeCalculationMethod.FIXED);
        when(feeType.getUnitPrice()).thenReturn(new BigDecimal("120000.00"));
        when(feeType.getIsActive()).thenReturn(Boolean.TRUE);

        FeeTypeResponse fResp = new FeeTypeMapper().toResponse(feeType);
        assertThat(fResp.buildingId()).isNull();
        assertThat(fResp.unitPrice()).isEqualByComparingTo("120000.00");
    }

    @Test
    void invoiceAndPaymentMappers_shouldCalculateRemainingAmountAndMapOrder() {
        when(apartment.getApartmentId()).thenReturn(100L);
        when(feeType.getFeeTypeId()).thenReturn(20L);

        when(invoice.getInvoiceId()).thenReturn(50L);
        when(invoice.getApartment()).thenReturn(apartment);
        when(invoice.getInvoiceNumber()).thenReturn("INV-202612-A101-01");
        when(invoice.getBillingPeriod()).thenReturn(LocalDate.of(2026, 12, 1));
        when(invoice.getTotalAmount()).thenReturn(new BigDecimal("1000000.00"));
        when(invoice.getPaidAmount()).thenReturn(new BigDecimal("400000.00"));
        when(invoice.getInvoiceStatus()).thenReturn(InvoiceStatus.PARTIAL);

        when(invoiceDetail.getInvoiceDetailId()).thenReturn(500L);
        when(invoiceDetail.getFeeType()).thenReturn(feeType);
        when(invoiceDetail.getFeeNameSnapshot()).thenReturn("Management Fee");
        when(invoiceDetail.getCalculationMethodSnapshot()).thenReturn(FeeCalculationMethod.PER_AREA);
        when(invoiceDetail.getQuantity()).thenReturn(new BigDecimal("50.00"));
        when(invoiceDetail.getUnitPrice()).thenReturn(new BigDecimal("20000.00"));
        when(invoiceDetail.getAmount()).thenReturn(new BigDecimal("1000000.00"));

        InvoiceResponse invResp = new InvoiceMapper().toResponse(invoice, List.of(invoiceDetail));
        assertThat(invResp.remainingAmount()).isEqualByComparingTo("600000.00");
        assertThat(invResp.details()).hasSize(1);

        when(user.getUserId()).thenReturn(1L);
        when(paymentOrder.getPaymentOrderId()).thenReturn(70L);
        when(paymentOrder.getInvoice()).thenReturn(invoice);
        when(paymentOrder.getUser()).thenReturn(user);
        when(paymentOrder.getOrderCode()).thenReturn("ORD-001");
        when(paymentOrder.getAmount()).thenReturn(new BigDecimal("600000.00"));
        when(paymentOrder.getPaymentMethod()).thenReturn(PaymentMethod.VNPAY);
        when(paymentOrder.getPaymentStatus()).thenReturn(PaymentOrderStatus.PENDING);
        when(paymentOrder.getIdempotencyKey()).thenReturn("idem-001");

        PaymentOrderResponse payResp = new PaymentMapper().toOrderResponse(paymentOrder);
        assertThat(payResp.invoiceId()).isEqualTo(50L);
        assertThat(payResp.amount()).isEqualByComparingTo("600000.00");
    }
}
