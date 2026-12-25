package com.bluemoon.user.controller;

import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.api.PaginationUtils;
import com.bluemoon.user.dto.AssignBuildingRoleRequest;
import com.bluemoon.user.dto.AssignRoleRequest;
import com.bluemoon.user.dto.CreateUserRequest;
import com.bluemoon.user.dto.UserResponse;
import com.bluemoon.user.service.UserAdminService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("userId", "email", "fullName", "status", "createdAt");

    private final UserAdminService userAdminService;

    public AdminUserController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.ok("User created", userAdminService.createUser(request));
    }

    @GetMapping
    public ApiResponse<PageResponse<UserResponse>> listUsers(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "createdAt");
        return ApiResponse.ok(userAdminService.listUsers(pageable));
    }

    @PatchMapping("/{userId}/lock")
    public ApiResponse<UserResponse> lockUser(@PathVariable Long userId, Authentication authentication) {
        return ApiResponse.ok("User locked", userAdminService.lockUser(userId, authentication.getName()));
    }

    @PatchMapping("/{userId}/unlock")
    public ApiResponse<UserResponse> unlockUser(@PathVariable Long userId) {
        return ApiResponse.ok("User unlocked", userAdminService.unlockUser(userId));
    }

    @PostMapping("/{userId}/roles")
    public ApiResponse<Void> assignRole(
            @PathVariable Long userId,
            @Valid @RequestBody AssignRoleRequest request
    ) {
        userAdminService.assignRole(userId, request);
        return ApiResponse.ok("Role assigned", null);
    }

    @DeleteMapping("/{userId}/roles/{roleCode}")
    public ApiResponse<Void> revokeRole(
            @PathVariable Long userId,
            @PathVariable String roleCode
    ) {
        userAdminService.revokeRole(userId, roleCode);
        return ApiResponse.ok("Role revoked", null);
    }

    @PostMapping("/{userId}/building-roles")
    public ApiResponse<Void> assignBuildingRole(
            @PathVariable Long userId,
            @Valid @RequestBody AssignBuildingRoleRequest request
    ) {
        userAdminService.assignBuildingRole(userId, request);
        return ApiResponse.ok("Building role assigned", null);
    }

    @DeleteMapping("/{userId}/building-roles/{buildingId}/{roleCode}")
    public ApiResponse<Void> revokeBuildingRole(
            @PathVariable Long userId,
            @PathVariable Long buildingId,
            @PathVariable String roleCode
    ) {
        userAdminService.revokeBuildingRole(userId, buildingId, roleCode);
        return ApiResponse.ok("Building role revoked", null);
    }
}
