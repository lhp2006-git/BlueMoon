package com.bluemoon.building;

import com.bluemoon.apartment.controller.ApartmentController;
import com.bluemoon.apartment.dto.ApartmentResponse;
import com.bluemoon.apartment.entity.ApartmentStatus;
import com.bluemoon.apartment.service.ApartmentService;
import com.bluemoon.building.controller.BuildingController;
import com.bluemoon.building.dto.BuildingResponse;
import com.bluemoon.building.dto.BuildingStatisticsResponse;
import com.bluemoon.building.entity.BuildingStatus;
import com.bluemoon.building.service.BuildingService;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.GlobalExceptionHandler;
import com.bluemoon.config.SecurityConfig;
import com.bluemoon.security.JwtAuthenticationFilter;
import com.bluemoon.security.JwtTokenProvider;
import com.bluemoon.security.TokenBlacklistService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {BuildingController.class, ApartmentController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class BuildingApartmentIntegrationTest {
    @org.springframework.test.context.bean.override.mockito.MockitoBean private com.bluemoon.user.repository.UserRepository userRepository;
    @org.springframework.test.context.bean.override.mockito.MockitoBean private com.bluemoon.user.repository.UserRoleRepository userRoleRepository;


    @Autowired private MockMvc mockMvc;

    @MockitoBean private BuildingService buildingService;
    @MockitoBean private ApartmentService apartmentService;
    @MockitoBean private JwtTokenProvider jwtTokenProvider;
    @MockitoBean private TokenBlacklistService tokenBlacklistService;

    @Test
    @WithMockUser(username = "admin@bluemoon.vn", roles = {"ADMIN"})
    void adminCanCreateAndListBuildingsStatisticsAndApartments() throws Exception {
        BuildingResponse b = new BuildingResponse(
                10L, "BM-A", "BlueMoon Tower A", "123 Nguyen Trai", BuildingStatus.ACTIVE,
                20, 200, 150, 50, new BigDecimal("75.00"), Instant.now(), Instant.now()
        );
        when(buildingService.createBuilding(any())).thenReturn(b);

        mockMvc.perform(post("/api/buildings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"buildingCode\":\"BM-A\",\"buildingName\":\"BlueMoon Tower A\",\"address\":\"123 Nguyen Trai\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.buildingCode").value("BM-A"))
                .andExpect(jsonPath("$.data.totalApartments").value(200));

        when(buildingService.listBuildings(eq("Nguyen Trai"), eq(BuildingStatus.ACTIVE), eq("admin@bluemoon.vn"), any()))
                .thenReturn(new PageResponse<>(List.of(b), 0, 10, 1, 1, true, true));

        mockMvc.perform(get("/api/buildings")
                        .param("keyword", "Nguyen Trai")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].buildingCode").value("BM-A"))
                .andExpect(jsonPath("$.data.content[0].occupiedApartments").value(150))
                .andExpect(jsonPath("$.data.content[0].vacantApartments").value(50));

        when(buildingService.getBuildingStatistics(10L, "admin@bluemoon.vn"))
                .thenReturn(new BuildingStatisticsResponse(10L, 20, 200, 150, 50, 0, new BigDecimal("75.00")));

        mockMvc.perform(get("/api/buildings/10/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.occupancyRate").value(75.00));

        ApartmentResponse apt = new ApartmentResponse(
                100L, 10L, "BM-A", "BlueMoon Tower A", "A101", 1,
                new BigDecimal("75.50"), 2, ApartmentStatus.VACANT, 0L, Instant.now(), Instant.now()
        );
        when(apartmentService.createApartment(eq(10L), any(), eq("admin@bluemoon.vn"))).thenReturn(apt);

        mockMvc.perform(post("/api/buildings/10/apartments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"apartmentCode\":\"A101\",\"floorNumber\":1,\"areaM2\":75.50,\"bedroomCount\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.apartmentCode").value("A101"));

        when(apartmentService.listApartments(eq(10L), any(), any(), any(), eq("admin@bluemoon.vn"), any()))
                .thenReturn(new PageResponse<>(List.of(apt), 0, 20, 1, 1, true, true));

        mockMvc.perform(get("/api/apartments").param("buildingId", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].apartmentCode").value("A101"))
                .andExpect(jsonPath("$.data.content[0].buildingName").value("BlueMoon Tower A"));

        when(apartmentService.listApartmentsByBuilding(eq(10L), any(), any(), any(), eq("admin@bluemoon.vn"), any()))
                .thenReturn(new PageResponse<>(List.of(apt), 0, 20, 1, 1, true, true));

        mockMvc.perform(get("/api/buildings/10/apartments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].apartmentCode").value("A101"));
    }

    @Test
    @WithMockUser(username = "resident@bluemoon.vn", roles = {"RESIDENT"})
    void residentCannotCreateBuildingOrUpdateApartmentStatus_butCanGetOwnApartment() throws Exception {
        mockMvc.perform(post("/api/buildings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"buildingCode\":\"BM-B\",\"buildingName\":\"Tower B\",\"address\":\"456 Street\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(patch("/api/apartments/100/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"MAINTENANCE\"}"))
                .andExpect(status().isForbidden());

        ApartmentResponse apt = new ApartmentResponse(
                100L, 10L, "BM-A", "BlueMoon Tower A", "A101", 1,
                new BigDecimal("75.50"), 2, ApartmentStatus.OCCUPIED, 2L, Instant.now(), Instant.now()
        );
        when(apartmentService.getApartment(100L, "resident@bluemoon.vn")).thenReturn(apt);

        mockMvc.perform(get("/api/apartments/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.apartmentId").value(100))
                .andExpect(jsonPath("$.data.currentResidentCount").value(2));
    }

    @Test
    @WithMockUser(username = "manager@bluemoon.vn", roles = {"MANAGER"})
    void invalidEnumQueryParam_returns400BadRequest() throws Exception {
        mockMvc.perform(get("/api/buildings/10/apartments").param("status", "INVALID_STATUS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void corsPreflightRequest_allowsConfiguredOrigin() throws Exception {
        mockMvc.perform(options("/api/buildings")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization,Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"));
    }
}
