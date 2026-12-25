package com.bluemoon.auth.service;

import com.bluemoon.auth.dto.ChangePasswordRequest;
import com.bluemoon.auth.dto.LoginRequest;
import com.bluemoon.auth.dto.LoginResponse;
import com.bluemoon.building.repository.BuildingUserRoleRepository;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.common.exception.UnauthorizedException;
import com.bluemoon.security.JwtProperties;
import com.bluemoon.security.JwtTokenProvider;
import com.bluemoon.security.TokenBlacklistService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.entity.UserStatus;
import com.bluemoon.user.repository.UserRepository;
import com.bluemoon.user.repository.UserRoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String TEST_SECRET =
            "dGVzdC1qd3Qtc2VjcmV0LWtleS1mb3ItYmx1ZW1vb24tdW5pdC10ZXN0cy1vbmx5LTIwMjY=";

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserRoleRepository userRoleRepository;
    @Mock
    private BuildingUserRoleRepository buildingUserRoleRepository;

    private PasswordEncoder passwordEncoder;
    private JwtTokenProvider jwtTokenProvider;
    private TokenBlacklistService tokenBlacklistService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtTokenProvider = new JwtTokenProvider(new JwtProperties(TEST_SECRET, 60_000L, 300_000L, "bluemoon-test"));
        tokenBlacklistService = new TokenBlacklistService();
        authService = new AuthService(
                userRepository, userRoleRepository, buildingUserRoleRepository,
                passwordEncoder, jwtTokenProvider, tokenBlacklistService
        );
    }

    @Test
    void login_withValidCredentials_returnsJwtAndUserWithoutPasswordHash() {
        User user = User.create("admin@bluemoon.vn", passwordEncoder.encode("StrongPass123!"), "Admin", "0901234567");
        when(userRepository.findByEmailIgnoreCase("admin@bluemoon.vn")).thenReturn(Optional.of(user));
        when(userRoleRepository.findByIdUserId(any())).thenReturn(List.of());
        when(buildingUserRoleRepository.findByIdUserId(any())).thenReturn(List.of());

        LoginResponse response = authService.login(new LoginRequest("admin@bluemoon.vn", "StrongPass123!"));

        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().email()).isEqualTo("admin@bluemoon.vn");
        assertThat(jwtTokenProvider.validateToken(response.accessToken())).isTrue();
    }

    @Test
    void login_withWrongPassword_throwsUnauthorized() {
        User user = User.create("admin@bluemoon.vn", passwordEncoder.encode("StrongPass123!"), "Admin", null);
        when(userRepository.findByEmailIgnoreCase("admin@bluemoon.vn")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("admin@bluemoon.vn", "WrongPass")))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void login_withLockedAccount_throwsForbidden() {
        User locked = User.create("locked@bluemoon.vn", passwordEncoder.encode("StrongPass123!"), "Locked User", null);
        locked.setStatus(UserStatus.LOCKED);
        when(userRepository.findByEmailIgnoreCase("locked@bluemoon.vn")).thenReturn(Optional.of(locked));

        assertThatThrownBy(() -> authService.login(new LoginRequest("locked@bluemoon.vn", "StrongPass123!")))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("locked");
    }

    @Test
    void logout_revokesTokenJtiInBlacklist() {
        String token = jwtTokenProvider.generateAccessToken(1L, "admin@bluemoon.vn", List.of("ADMIN"));
        String jti = jwtTokenProvider.extractJti(token);

        authService.logout("Bearer " + token);

        assertThat(tokenBlacklistService.isRevoked(jti)).isTrue();
    }

    @Test
    void changePassword_updatesHashAndRejectsWrongCurrentPassword() {
        User user = User.create("user@bluemoon.vn", passwordEncoder.encode("OldPass123!"), "User", null);
        when(userRepository.findByEmailIgnoreCase("user@bluemoon.vn")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.changePassword(
                "user@bluemoon.vn", new ChangePasswordRequest("WrongOld!", "NewPass123!")))
                .isInstanceOf(BadRequestException.class);

        authService.changePassword("user@bluemoon.vn", new ChangePasswordRequest("OldPass123!", "NewPass123!"));

        assertThat(passwordEncoder.matches("NewPass123!", user.getPasswordHash())).isTrue();
        verify(userRepository).save(user);
    }
}
