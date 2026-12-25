package com.bluemoon.invoice.service;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ResidencyStatus;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.apartment.repository.ApartmentResidentRepository;
import com.bluemoon.building.entity.Building;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.fee.entity.FeeCalculationMethod;
import com.bluemoon.fee.entity.FeeType;
import com.bluemoon.fee.repository.FeeTypeRepository;
import com.bluemoon.fee.service.FeeCalculationEngine;
import com.bluemoon.invoice.dto.AddInvoiceDetailRequest;
import com.bluemoon.invoice.dto.ApartmentDebtResponse;
import com.bluemoon.invoice.dto.CreateInvoiceRequest;
import com.bluemoon.invoice.dto.InvoiceDetailRequest;
import com.bluemoon.invoice.dto.InvoiceResponse;
import com.bluemoon.invoice.entity.Invoice;
import com.bluemoon.invoice.entity.InvoiceDetail;
import com.bluemoon.invoice.entity.InvoiceStatus;
import com.bluemoon.invoice.mapper.InvoiceMapper;
import com.bluemoon.invoice.repository.InvoiceDetailRepository;
import com.bluemoon.invoice.repository.InvoiceRepository;
import com.bluemoon.payment.entity.PaymentOrder;
import com.bluemoon.payment.entity.PaymentOrderStatus;
import com.bluemoon.payment.repository.PaymentOrderRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    @Mock private InvoiceRepository invoiceRepository;
    @Mock private InvoiceDetailRepository invoiceDetailRepository;
    @Mock private ApartmentRepository apartmentRepository;
    @Mock private ApartmentResidentRepository apartmentResidentRepository;
    @Mock private FeeTypeRepository feeTypeRepository;
    @Mock private PaymentOrderRepository paymentOrderRepository;
    @Mock private UserRepository userRepository;
    @Mock private AccessControlService accessControlService;

    @Mock private User accountantUser;
    @Mock private Building building;
    @Mock private Apartment apartment;

    private InvoiceService invoiceService;

    @BeforeEach
    void setUp() {
        invoiceService = new InvoiceService(
                invoiceRepository,
                invoiceDetailRepository,
                apartmentRepository,
                apartmentResidentRepository,
                feeTypeRepository,
                paymentOrderRepository,
                userRepository,
                accessControlService,
                new FeeCalculationEngine(),
                new InvoiceMapper()
        );
    }

    private void stubAccountantAndApartment() {
        when(userRepository.findByEmailIgnoreCase("accountant@bluemoon.vn")).thenReturn(Optional.of(accountantUser));
        when(accountantUser.getUserId()).thenReturn(3L);
        when(apartmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(apartment));
        when(apartment.getBuilding()).thenReturn(building);
        when(building.getBuildingId()).thenReturn(10L);
    }

    @Test
    void createInvoice_calculatesAllFourMethodsAndSnapshotsOnBackend() {
        stubAccountantAndApartment();
        when(apartment.getApartmentId()).thenReturn(100L);
        when(apartment.getAreaM2()).thenReturn(new BigDecimal("80.00"));
        when(invoiceRepository.existsByInvoiceNumber("INV-202612-A101")).thenReturn(false);
        when(invoiceRepository.existsByApartmentApartmentIdAndBillingPeriodAndInvoiceStatusNot(
                100L, LocalDate.of(2026, 12, 1), InvoiceStatus.CANCELLED
        )).thenReturn(false);
        when(apartmentResidentRepository.countByApartmentApartmentIdAndResidentStatus(100L, ResidencyStatus.ACTIVE))
                .thenReturn(4L);

        FeeType fixedFee = mockFeeType(1L, null, "Parking Fee", FeeCalculationMethod.FIXED, "120000.00");
        FeeType areaFee = mockFeeType(2L, building, "Management Fee", FeeCalculationMethod.PER_AREA, "15000.00");
        FeeType personFee = mockFeeType(3L, null, "Trash Fee", FeeCalculationMethod.PER_PERSON, "25000.00");
        FeeType meteredFee = mockFeeType(4L, null, "Water Fee", FeeCalculationMethod.METERED, "12500.00");

        when(feeTypeRepository.findById(1L)).thenReturn(Optional.of(fixedFee));
        when(feeTypeRepository.findById(2L)).thenReturn(Optional.of(areaFee));
        when(feeTypeRepository.findById(3L)).thenReturn(Optional.of(personFee));
        when(feeTypeRepository.findById(4L)).thenReturn(Optional.of(meteredFee));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));
        when(invoiceDetailRepository.save(any(InvoiceDetail.class))).thenAnswer(inv -> inv.getArgument(0));

        // Even if client sends quantity=999 for FIXED/PER_AREA/PER_PERSON, backend overrides with authoritative values
        CreateInvoiceRequest request = new CreateInvoiceRequest(
                100L, "INV-202612-A101",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15),
                "December billing",
                List.of(
                        new InvoiceDetailRequest(1L, new BigDecimal("999.00"), "Motorbike"),
                        new InvoiceDetailRequest(2L, new BigDecimal("1.00"), null),
                        new InvoiceDetailRequest(3L, new BigDecimal("1.00"), null),
                        new InvoiceDetailRequest(4L, new BigDecimal("10.50"), "Water usage")
                )
        );

        InvoiceResponse response = invoiceService.createInvoice(request, "accountant@bluemoon.vn");

        // 120,000 + (80 * 15,000 = 1,200,000) + (4 * 25,000 = 100,000) + (10.50 * 12,500 = 131,250) = 1,551,250.00
        assertThat(response.totalAmount()).isEqualByComparingTo("1551250.00");
        assertThat(response.paidAmount()).isEqualByComparingTo("0.00");
        assertThat(response.remainingAmount()).isEqualByComparingTo("1551250.00");
        assertThat(response.invoiceStatus()).isEqualTo(InvoiceStatus.ISSUED);
        assertThat(response.details()).hasSize(4);
        assertThat(response.details().get(0).quantity()).isEqualByComparingTo("1.00");
        assertThat(response.details().get(1).quantity()).isEqualByComparingTo("80.00");
        assertThat(response.details().get(2).quantity()).isEqualByComparingTo("4.00");
        assertThat(response.details().get(3).amount()).isEqualByComparingTo("131250.00");
    }

    @Test
    void createInvoice_duplicateBillingPeriod_shouldThrowConflict() {
        stubAccountantAndApartment();
        when(apartment.getApartmentId()).thenReturn(100L);
        when(invoiceRepository.existsByInvoiceNumber("INV-202612-DUP")).thenReturn(false);
        when(invoiceRepository.existsByApartmentApartmentIdAndBillingPeriodAndInvoiceStatusNot(
                100L, LocalDate.of(2026, 12, 1), InvoiceStatus.CANCELLED
        )).thenReturn(true);

        CreateInvoiceRequest request = new CreateInvoiceRequest(
                100L, "INV-202612-DUP",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15),
                null,
                List.of(new InvoiceDetailRequest(1L, BigDecimal.ONE, null))
        );

        assertThatThrownBy(() -> invoiceService.createInvoice(request, "accountant@bluemoon.vn"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("billing period");
    }

    @Test
    void createInvoice_nonFirstDayBillingPeriodOrDueBeforeIssue_shouldThrowBadRequest() {
        stubAccountantAndApartment();

        CreateInvoiceRequest badPeriod = new CreateInvoiceRequest(
                100L, "INV-BAD-PERIOD",
                LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 20),
                null, List.of(new InvoiceDetailRequest(1L, BigDecimal.ONE, null))
        );
        assertThatThrownBy(() -> invoiceService.createInvoice(badPeriod, "accountant@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class);

        CreateInvoiceRequest badDue = new CreateInvoiceRequest(
                100L, "INV-BAD-DUE",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 5),
                null, List.of(new InvoiceDetailRequest(1L, BigDecimal.ONE, null))
        );
        assertThatThrownBy(() -> invoiceService.createInvoice(badDue, "accountant@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void addDetailAndCancel_blockedWhenInvoiceAlreadyHasPayment() {
        when(userRepository.findByEmailIgnoreCase("accountant@bluemoon.vn")).thenReturn(Optional.of(accountantUser));
        when(accountantUser.getUserId()).thenReturn(3L);
        when(apartment.getBuilding()).thenReturn(building);
        when(building.getBuildingId()).thenReturn(10L);

        Invoice partialInvoice = Invoice.create(
                apartment, "INV-PARTIAL",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15), null
        );
        partialInvoice.setTotalAmount(new BigDecimal("1000000.00"));
        partialInvoice.setPaidAmount(new BigDecimal("400000.00"));
        partialInvoice.setInvoiceStatus(InvoiceStatus.PARTIAL);

        when(invoiceRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(partialInvoice));

        assertThatThrownBy(() -> invoiceService.addInvoiceDetail(
                50L, new AddInvoiceDetailRequest(1L, BigDecimal.ONE, null, null, null), "accountant@bluemoon.vn"
        )).isInstanceOf(ConflictException.class);

        assertThatThrownBy(() -> invoiceService.cancelInvoice(50L, "accountant@bluemoon.vn"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void getApartmentDebt_aggregatesNonCancelledInvoicesAndConfirmedPayments() {
        when(userRepository.findByEmailIgnoreCase("accountant@bluemoon.vn")).thenReturn(Optional.of(accountantUser));
        when(accountantUser.getUserId()).thenReturn(3L);
        when(apartmentRepository.existsById(100L)).thenReturn(true);

        Invoice overduePartial = mock(Invoice.class);
        when(overduePartial.getInvoiceId()).thenReturn(1L);
        when(overduePartial.getInvoiceNumber()).thenReturn("INV-202611");
        when(overduePartial.getBillingPeriod()).thenReturn(LocalDate.of(2026, 11, 1));
        when(overduePartial.getDueDate()).thenReturn(LocalDate.now().minusDays(10));
        when(overduePartial.getTotalAmount()).thenReturn(new BigDecimal("1000000.00"));
        when(overduePartial.getPaidAmount()).thenReturn(new BigDecimal("300000.00"));
        when(overduePartial.getInvoiceStatus()).thenReturn(InvoiceStatus.PARTIAL);

        Invoice currentIssued = mock(Invoice.class);
        when(currentIssued.getInvoiceId()).thenReturn(2L);
        when(currentIssued.getInvoiceNumber()).thenReturn("INV-202612");
        when(currentIssued.getBillingPeriod()).thenReturn(LocalDate.of(2026, 12, 1));
        when(currentIssued.getDueDate()).thenReturn(LocalDate.now().plusDays(10));
        when(currentIssued.getTotalAmount()).thenReturn(new BigDecimal("500000.00"));
        when(currentIssued.getPaidAmount()).thenReturn(BigDecimal.ZERO);
        when(currentIssued.getInvoiceStatus()).thenReturn(InvoiceStatus.ISSUED);

        PaymentOrder confirmedOrder = mock(PaymentOrder.class);
        when(confirmedOrder.getInvoice()).thenReturn(overduePartial);
        when(confirmedOrder.getAmount()).thenReturn(new BigDecimal("400000.00"));

        when(invoiceRepository.findByApartmentApartmentIdAndInvoiceStatusNot(100L, InvoiceStatus.CANCELLED))
                .thenReturn(List.of(overduePartial, currentIssued));
        when(paymentOrderRepository.findByInvoiceApartmentApartmentIdAndPaymentStatus(100L, PaymentOrderStatus.SUCCEEDED))
                .thenReturn(List.of(confirmedOrder));

        ApartmentDebtResponse debt = invoiceService.getApartmentDebt(100L, "accountant@bluemoon.vn");

        assertThat(debt.totalInvoicedAmount()).isEqualByComparingTo("1500000.00");
        assertThat(debt.totalConfirmedPaidAmount()).isEqualByComparingTo("400000.00");
        assertThat(debt.totalRemainingDebt()).isEqualByComparingTo("1100000.00");
        assertThat(debt.overdueDebtAmount()).isEqualByComparingTo("600000.00");
        assertThat(debt.unpaidInvoiceCount()).isEqualTo(2);
        assertThat(debt.overdueInvoiceCount()).isEqualTo(1);
    }

    private FeeType mockFeeType(Long id, Building scopeBuilding, String name, FeeCalculationMethod method, String price) {
        FeeType ft = mock(FeeType.class);
        when(ft.getFeeTypeId()).thenReturn(id);
        when(ft.getBuilding()).thenReturn(scopeBuilding);
        when(ft.getFeeName()).thenReturn(name);
        when(ft.getCalculationMethod()).thenReturn(method);
        when(ft.getUnitPrice()).thenReturn(new BigDecimal(price));
        when(ft.getIsActive()).thenReturn(Boolean.TRUE);
        when(ft.getEffectiveFrom()).thenReturn(LocalDate.of(2026, 1, 1));
        when(ft.getEffectiveTo()).thenReturn(null);
        return ft;
    }
}
