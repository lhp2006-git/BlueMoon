package com.bluemoon.security;

import com.bluemoon.apartment.controller.ApartmentOwnershipController;
import com.bluemoon.apartment.controller.ApartmentResidentController;
import com.bluemoon.apartment.controller.ContractController;
import com.bluemoon.apartment.dto.ApartmentResidentResponse;
import com.bluemoon.apartment.dto.ContractResponse;
import com.bluemoon.apartment.dto.OwnershipResponse;
import com.bluemoon.apartment.entity.ContractStatus;
import com.bluemoon.apartment.entity.RelationType;
import com.bluemoon.apartment.entity.ResidencyStatus;
import com.bluemoon.apartment.service.ApartmentOwnershipService;
import com.bluemoon.apartment.service.ApartmentResidentService;
import com.bluemoon.apartment.service.ContractService;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.GlobalExceptionHandler;
import com.bluemoon.config.SecurityConfig;
import com.bluemoon.resident.controller.ResidentController;
import com.bluemoon.resident.dto.ResidentResponse;
import com.bluemoon.resident.entity.ResidentStatus;
import com.bluemoon.resident.service.ResidentService;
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
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        ResidentController.class,
        ApartmentOwnershipController.class,
        ApartmentResidentController.class,
        ContractController.class
})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class ResidentOwnershipContractWebTest {
    @org.springframework.test.context.bean.override.mockito.MockitoBean private com.bluemoon.user.repository.UserRepository userRepository;
    @org.springframework.test.context.bean.override.mockito.MockitoBean private com.bluemoon.user.repository.UserRoleRepository userRoleRepository;


    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private ResidentService residentService;
    @MockitoBean private ApartmentOwnershipService ownershipService;
    @MockitoBean private ApartmentResidentService apartmentResidentService;
    @MockitoBean private ContractService contractService;
    @MockitoBean private JwtTokenProvider jwtTokenProvider;
    @MockitoBean private TokenBlacklistService tokenBlacklistService;

    @Test
    void unauthenticatedAccess_returns401() throws Exception {
        mockMvc.perform(get("/api/residents"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/apartments/100/ownerships"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/contracts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "resident@bluemoon.vn", roles = {"RESIDENT"})
    void residentCannotCreateResidentOwnershipResidencyOrContract_returns403() throws Exception {
        mockMvc.perform(post("/api/residents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Test User\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/apartments/100/ownerships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"residentId\":1,\"ownershipShare\":50.00,\"validFrom\":\"2026-01-01\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/apartments/100/residents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"residentId\":1,\"relationType\":\"FAMILY_MEMBER\",\"moveInDate\":\"2026-01-01\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/contracts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"apartmentId\":100,\"lessorResidentId\":1,\"tenantResidentId\":2,\"contractNumber\":\"HD-1\",\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\",\"monthlyRent\":10000000}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "accountant@bluemoon.vn", roles = {"ACCOUNTANT"})
    void accountantCannotMutateOwnershipOrContract_returns403() throws Exception {
        mockMvc.perform(post("/api/apartments/100/ownerships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"residentId\":1,\"ownershipShare\":50.00,\"validFrom\":\"2026-01-01\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/contracts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"apartmentId\":100,\"lessorResidentId\":1,\"tenantResidentId\":2,\"contractNumber\":\"HD-1\",\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\",\"monthlyRent\":10000000}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "manager@bluemoon.vn", roles = {"MANAGER"})
    void managerCanCreateResidentOwnershipResidencyAndContract_returns201() throws Exception {
        ResidentResponse res = new ResidentResponse(
                1L, null, "Nguyen Van A", "0901234567", null, null, ResidentStatus.ACTIVE, Instant.now(), Instant.now()
        );
        when(residentService.createResident(any(), any())).thenReturn(res);

        mockMvc.perform(post("/api/residents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Nguyen Van A\",\"phone\":\"0901234567\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.fullName").value("Nguyen Van A"));

        OwnershipResponse own = new OwnershipResponse(
                10L, 100L, 1L, new BigDecimal("60.00"), LocalDate.of(2026, 1, 1), null
        );
        when(ownershipService.createOwnership(eq(100L), any(), eq("manager@bluemoon.vn"))).thenReturn(own);

        mockMvc.perform(post("/api/apartments/100/ownerships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"residentId\":1,\"ownershipShare\":60.00,\"validFrom\":\"2026-01-01\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.ownershipShare").value(60.00));

        ApartmentResidentResponse ar = new ApartmentResidentResponse(
                20L, 100L, 1L, "Nguyen Van A", null, RelationType.FAMILY_MEMBER,
                LocalDate.of(2026, 1, 1), null, ResidencyStatus.ACTIVE, Instant.now(), Instant.now()
        );
        when(apartmentResidentService.addApartmentResident(eq(100L), any(), eq("manager@bluemoon.vn"))).thenReturn(ar);

        mockMvc.perform(post("/api/apartments/100/residents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"residentId\":1,\"relationType\":\"FAMILY_MEMBER\",\"moveInDate\":\"2026-01-01\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.relationType").value("FAMILY_MEMBER"));

        ContractResponse contract = new ContractResponse(
                30L, 100L, 1L, 2L, "HD-2026-01",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                new BigDecimal("10000000.00"), BigDecimal.ZERO, ContractStatus.ACTIVE, null
        );
        when(contractService.createContract(any(), eq("manager@bluemoon.vn"))).thenReturn(contract);

        mockMvc.perform(post("/api/contracts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"apartmentId\":100,\"lessorResidentId\":1,\"tenantResidentId\":2,\"contractNumber\":\"HD-2026-01\",\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-31\",\"monthlyRent\":10000000}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.contractNumber").value("HD-2026-01"));
    }

    @Test
    @WithMockUser(username = "manager@bluemoon.vn", roles = {"MANAGER"})
    void invalidOwnershipShareAbove100_returns400ValidationError() throws Exception {
        mockMvc.perform(post("/api/apartments/100/ownerships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"residentId\":1,\"ownershipShare\":150.00,\"validFrom\":\"2026-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @WithMockUser(username = "resident@bluemoon.vn", roles = {"RESIDENT"})
    void residentCanViewOwnApartmentOwnerships_returns200() throws Exception {
        PageResponse<OwnershipResponse> page = new PageResponse<>(
                List.of(new OwnershipResponse(10L, 100L, 1L, new BigDecimal("100.00"), LocalDate.of(2026, 1, 1), null)),
                0, 20, 1, 1, true, true
        );
        when(ownershipService.listOwnerships(eq(100L), any(), eq("resident@bluemoon.vn"), any())).thenReturn(page);

        mockMvc.perform(get("/api/apartments/100/ownerships"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].ownershipShare").value(100.00));
    }
}
