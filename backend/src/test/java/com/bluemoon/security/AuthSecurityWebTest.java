package com.bluemoon.security;

import com.bluemoon.auth.controller.AuthController;
import com.bluemoon.auth.service.AuthService;
import com.bluemoon.common.exception.GlobalExceptionHandler;
import com.bluemoon.config.SecurityConfig;
import com.bluemoon.user.controller.AdminUserController;
import com.bluemoon.user.dto.UserResponse;
import com.bluemoon.user.entity.UserStatus;
import com.bluemoon.user.service.UserAdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AuthController.class, AdminUserController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class AuthSecurityWebTest {
    @org.springframework.test.context.bean.override.mockito.MockitoBean private com.bluemoon.user.repository.UserRepository userRepository;
    @org.springframework.test.context.bean.override.mockito.MockitoBean private com.bluemoon.user.repository.UserRoleRepository userRoleRepository;


    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private UserAdminService userAdminService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @Test
    void unauthenticatedAccessToMe_returns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @WithMockUser(username = "manager@bluemoon.vn", roles = {"MANAGER"})
    void nonAdminAccessToAdminEndpoint_returns403() throws Exception {
        mockMvc.perform(patch("/api/admin/users/2/lock"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @WithMockUser(username = "admin@bluemoon.vn", roles = {"ADMIN"})
    void adminLockUser_returns200() throws Exception {
        UserResponse locked = new UserResponse(2L, "user@bluemoon.vn", "User", null, UserStatus.LOCKED, Instant.now(), Instant.now());
        when(userAdminService.lockUser(2L, "admin@bluemoon.vn")).thenReturn(locked);

        mockMvc.perform(patch("/api/admin/users/2/lock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("LOCKED"));
    }
}
