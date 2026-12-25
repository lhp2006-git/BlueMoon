package com.bluemoon.invoice;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ResidencyStatus;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.apartment.repository.ApartmentResidentRepository;
import com.bluemoon.building.entity.Building;
import com.bluemoon.building.repository.BuildingRepository;
import com.bluemoon.common.exception.GlobalExceptionHandler;
import com.bluemoon.config.SecurityConfig;
import com.bluemoon.fee.controller.FeeTypeController;
import com.bluemoon.fee.entity.FeeCalculationMethod;
import com.bluemoon.fee.entity.FeeType;
import com.bluemoon.fee.mapper.FeeTypeMapper;
import com.bluemoon.fee.repository.FeeTypeRepository;
import com.bluemoon.fee.service.FeeCalculationEngine;
import com.bluemoon.fee.service.FeeTypeService;
import com.bluemoon.invoice.controller.ApartmentInvoiceController;
import com.bluemoon.invoice.controller.InvoiceController;
import com.bluemoon.invoice.entity.Invoice;
import com.bluemoon.invoice.entity.InvoiceDetail;
import com.bluemoon.invoice.entity.InvoiceStatus;
import com.bluemoon.invoice.mapper.InvoiceMapper;
import com.bluemoon.invoice.repository.InvoiceDetailRepository;
import com.bluemoon.invoice.repository.InvoiceRepository;
import com.bluemoon.invoice.service.InvoiceService;
import com.bluemoon.payment.entity.PaymentOrder;
import com.bluemoon.payment.entity.PaymentOrderStatus;
import com.bluemoon.payment.repository.PaymentOrderRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.security.JwtAuthenticationFilter;
import com.bluemoon.security.JwtTokenProvider;
import com.bluemoon.security.TokenBlacklistService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end Spring WebMvc + Security + Service + FeeCalculationEngine integration test
 * covering invoice creation, snapshot generation, metered reading line addition, and debt calculation.
 */
@WebMvcTest(controllers = {
        FeeTypeController.class,
        InvoiceController.class,
        ApartmentInvoiceController.class
})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        GlobalExceptionHandler.class,
        FeeCalculationEngine.class,
        FeeTypeMapper.class,
        InvoiceMapper.class,
        FeeTypeService.class,
        InvoiceService.class
})
@ActiveProfiles("test")
class InvoiceFlowIntegrationTest {


    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private FeeTypeRepository feeTypeRepository;
    @MockitoBean private BuildingRepository buildingRepository;
    @MockitoBean private InvoiceRepository invoiceRepository;
    @MockitoBean private InvoiceDetailRepository invoiceDetailRepository;
    @MockitoBean private ApartmentRepository apartmentRepository;
    @MockitoBean private ApartmentResidentRepository apartmentResidentRepository;
    @MockitoBean private PaymentOrderRepository paymentOrderRepository;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private com.bluemoon.user.repository.UserRoleRepository userRoleRepository;
    @MockitoBean private AccessControlService accessControlService;
    @MockitoBean private JwtTokenProvider jwtTokenProvider;
    @MockitoBean private TokenBlacklistService tokenBlacklistService;

    @Test
    @WithMockUser(username = "accountant@bluemoon.vn", roles = {"ACCOUNTANT"})
    void createInvoice_endToEnd_computesBackendTotalAndSnapshots() throws Exception {
        User accountant = mock(User.class);
        when(accountant.getUserId()).thenReturn(3L);
        when(userRepository.findByEmailIgnoreCase("accountant@bluemoon.vn")).thenReturn(Optional.of(accountant));

        Building building = mock(Building.class);
        when(building.getBuildingId()).thenReturn(10L);

        Apartment apartment = mock(Apartment.class);
        when(apartment.getApartmentId()).thenReturn(100L);
        when(apartment.getBuilding()).thenReturn(building);
        when(apartment.getAreaM2()).thenReturn(new BigDecimal("72.50"));
        when(apartmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(apartment));
        when(apartmentResidentRepository.countByApartmentApartmentIdAndResidentStatus(100L, ResidencyStatus.ACTIVE))
                .thenReturn(3L);

        when(invoiceRepository.existsByInvoiceNumber("INV-202612-A101")).thenReturn(false);
        when(invoiceRepository.existsByApartmentApartmentIdAndBillingPeriodAndInvoiceStatusNot(
                100L, LocalDate.of(2026, 12, 1), InvoiceStatus.CANCELLED
        )).thenReturn(false);

        FeeType areaFee = mockFeeType(1L, building, "Phi quan ly", FeeCalculationMethod.PER_AREA, "16500.00");
        FeeType personFee = mockFeeType(2L, null, "Phi ve sinh", FeeCalculationMethod.PER_PERSON, "30000.00");
        when(feeTypeRepository.findById(1L)).thenReturn(Optional.of(areaFee));
        when(feeTypeRepository.findById(2L)).thenReturn(Optional.of(personFee));

        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));
        when(invoiceDetailRepository.save(any(InvoiceDetail.class))).thenAnswer(inv -> inv.getArgument(0));

        String payload = """
                {
                  "apartmentId": 100,
                  "invoiceNumber": "INV-202612-A101",
                  "billingPeriod": "2026-12-01",
                  "issueDate": "2026-12-01",
                  "dueDate": "2026-12-15",
                  "notes": "Ky 12/2026",
                  "details": [
                    {"feeTypeId": 1, "quantity": 0.01, "description": "Management fee"},
                    {"feeTypeId": 2, "quantity": 0.01, "description": "Sanitation fee"}
                  ]
                }
                """;

        // 72.50 * 16500 = 1,196,250.00; 3 * 30000 = 90,000.00; Total = 1,286,250.00
        mockMvc.perform(post("/api/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalAmount").value(1286250.00))
                .andExpect(jsonPath("$.data.remainingAmount").value(1286250.00))
                .andExpect(jsonPath("$.data.invoiceStatus").value("ISSUED"))
                .andExpect(jsonPath("$.data.details[0].feeNameSnapshot").value("Phi quan ly"))
                .andExpect(jsonPath("$.data.details[0].quantity").value(72.50))
                .andExpect(jsonPath("$.data.details[0].unitPrice").value(16500.00))
                .andExpect(jsonPath("$.data.details[0].amount").value(1196250.00))
                .andExpect(jsonPath("$.data.details[1].quantity").value(3.00))
                .andExpect(jsonPath("$.data.details[1].amount").value(90000.00));
    }

    @Test
    @WithMockUser(username = "accountant@bluemoon.vn", roles = {"ACCOUNTANT"})
    void addInvoiceDetail_withMeterReadings_recalculatesInvoiceTotal() throws Exception {
        User accountant = mock(User.class);
        when(accountant.getUserId()).thenReturn(3L);
        when(userRepository.findByEmailIgnoreCase("accountant@bluemoon.vn")).thenReturn(Optional.of(accountant));

        Building building = mock(Building.class);
        when(building.getBuildingId()).thenReturn(10L);

        Apartment apartment = mock(Apartment.class);
        when(apartment.getApartmentId()).thenReturn(100L);
        when(apartment.getBuilding()).thenReturn(building);
        when(apartmentResidentRepository.countByApartmentApartmentIdAndResidentStatus(100L, ResidencyStatus.ACTIVE))
                .thenReturn(2L);

        Invoice invoice = Invoice.create(
                apartment, "INV-202612-A101",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15), null
        );
        when(invoiceRepository.findByIdForUpdate(55L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));

        FeeType waterFee = mockFeeType(4L, null, "Tien nuoc", FeeCalculationMethod.METERED, "15000.00");
        when(feeTypeRepository.findById(4L)).thenReturn(Optional.of(waterFee));
        when(invoiceDetailRepository.save(any(InvoiceDetail.class))).thenAnswer(inv -> inv.getArgument(0));
        when(invoiceDetailRepository.findByInvoiceInvoiceId(55L)).thenReturn(List.of());

        String payload = """
                {
                  "feeTypeId": 4,
                  "previousReading": 120.50,
                  "currentReading": 155.75,
                  "description": "Chi so nuoc thang 12"
                }
                """;

        // (155.75 - 120.50) = 35.25 * 15,000 = 528,750.00
        mockMvc.perform(post("/api/invoices/55/details")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalAmount").value(528750.00))
                .andExpect(jsonPath("$.data.details[0].quantity").value(35.25))
                .andExpect(jsonPath("$.data.details[0].amount").value(528750.00));
    }

    @Test
    @WithMockUser(username = "resident@bluemoon.vn", roles = {"RESIDENT"})
    void residentCannotCreateInvoiceOrFeeType_butCanViewOwnApartmentDebt() throws Exception {
        mockMvc.perform(post("/api/fee-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feeName\":\"Test\",\"calculationMethod\":\"FIXED\",\"unitPrice\":1000,\"effectiveFrom\":\"2026-01-01\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"apartmentId\":100,\"invoiceNumber\":\"INV-1\",\"billingPeriod\":\"2026-12-01\",\"issueDate\":\"2026-12-01\",\"dueDate\":\"2026-12-15\",\"details\":[{\"feeTypeId\":1,\"quantity\":1}]}"))
                .andExpect(status().isForbidden());

        User residentUser = mock(User.class);
        when(residentUser.getUserId()).thenReturn(8L);
        when(userRepository.findByEmailIgnoreCase("resident@bluemoon.vn")).thenReturn(Optional.of(residentUser));
        when(apartmentRepository.existsById(100L)).thenReturn(true);

        Invoice inv = mock(Invoice.class);
        when(inv.getInvoiceId()).thenReturn(1L);
        when(inv.getInvoiceNumber()).thenReturn("INV-202612-A101");
        when(inv.getBillingPeriod()).thenReturn(LocalDate.of(2026, 12, 1));
        when(inv.getDueDate()).thenReturn(LocalDate.now().plusDays(5));
        when(inv.getTotalAmount()).thenReturn(new BigDecimal("1000000.00"));
        when(inv.getPaidAmount()).thenReturn(new BigDecimal("250000.00"));
        when(inv.getInvoiceStatus()).thenReturn(InvoiceStatus.PARTIAL);

        PaymentOrder order = mock(PaymentOrder.class);
        when(order.getInvoice()).thenReturn(inv);
        when(order.getAmount()).thenReturn(new BigDecimal("250000.00"));

        when(invoiceRepository.findByApartmentApartmentIdAndInvoiceStatusNot(100L, InvoiceStatus.CANCELLED))
                .thenReturn(List.of(inv));
        when(paymentOrderRepository.findByInvoiceApartmentApartmentIdAndPaymentStatus(100L, PaymentOrderStatus.SUCCEEDED))
                .thenReturn(List.of(order));

        mockMvc.perform(get("/api/apartments/100/debt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalInvoicedAmount").value(1000000.00))
                .andExpect(jsonPath("$.data.totalConfirmedPaidAmount").value(250000.00))
                .andExpect(jsonPath("$.data.totalRemainingDebt").value(750000.00));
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
