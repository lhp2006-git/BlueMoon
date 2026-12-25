package com.bluemoon.auth.service;

import com.bluemoon.auth.dto.BuildingRoleDto;
import com.bluemoon.auth.dto.ChangePasswordRequest;
import com.bluemoon.auth.dto.CurrentUserResponse;
import com.bluemoon.auth.dto.LoginRequest;
import com.bluemoon.auth.dto.LoginResponse;
import com.bluemoon.building.repository.BuildingUserRoleRepository;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.common.exception.UnauthorizedException;
import com.bluemoon.security.JwtTokenProvider;
import com.bluemoon.security.TokenBlacklistService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.entity.UserStatus;
import com.bluemoon.user.repository.UserRepository;
import com.bluemoon.user.repository.UserRoleRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {

    private static final String BEARER_PREFIX = "Bearer ";

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final BuildingUserRoleRepository buildingUserRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistService tokenBlacklistService;

    public AuthService(
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            BuildingUserRoleRepository buildingUserRoleRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            TokenBlacklistService tokenBlacklistService
    ) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.buildingUserRoleRepository = buildingUserRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.tokenBlacklistService = tokenBlacklistService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        if (user.getStatus() == UserStatus.LOCKED) {
            throw new ForbiddenException("Account is locked");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ForbiddenException("Account is not active");
        }

        CurrentUserResponse currentUser = buildCurrentUser(user);
        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getUserId(), user.getEmail(), currentUser.roles());

        return new LoginResponse(
                accessToken,
                "Bearer",
                jwtTokenProvider.getAccessTokenExpirationMs(),
                currentUser
        );
    }

    public void logout(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            throw new UnauthorizedException("Missing Bearer token");
        }
        String token = authorizationHeader.substring(BEARER_PREFIX.length());
        if (!jwtTokenProvider.validateToken(token)) {
            throw new UnauthorizedException("Invalid or expired token");
        }
        tokenBlacklistService.revoke(
                jwtTokenProvider.extractJti(token),
                jwtTokenProvider.extractExpiration(token)
        );
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return buildCurrentUser(user);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new BadRequestException("New password must be different from current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    private CurrentUserResponse buildCurrentUser(User user) {
        List<String> roles = userRoleRepository.findByIdUserId(user.getUserId())
                .stream()
                .map(ur -> ur.getRole().getRoleCode())
                .toList();

        List<BuildingRoleDto> buildingRoles = buildingUserRoleRepository.findByIdUserId(user.getUserId())
                .stream()
                .map(bur -> new BuildingRoleDto(
                        bur.getBuilding().getBuildingId(),
                        bur.getBuilding().getBuildingCode(),
                        bur.getRole().getRoleCode()
                ))
                .toList();

        return new CurrentUserResponse(
                user.getUserId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getStatus(),
                roles,
                buildingRoles
        );
    }
}
