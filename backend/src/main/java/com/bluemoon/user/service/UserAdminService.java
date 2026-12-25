package com.bluemoon.user.service;

import com.bluemoon.building.entity.Building;
import com.bluemoon.building.entity.BuildingUserRole;
import com.bluemoon.building.entity.BuildingUserRoleId;
import com.bluemoon.building.repository.BuildingRepository;
import com.bluemoon.building.repository.BuildingUserRoleRepository;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.dto.AssignBuildingRoleRequest;
import com.bluemoon.user.dto.AssignRoleRequest;
import com.bluemoon.user.dto.CreateUserRequest;
import com.bluemoon.user.dto.UserResponse;
import com.bluemoon.user.entity.Role;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.entity.UserRole;
import com.bluemoon.user.entity.UserRoleId;
import com.bluemoon.user.entity.UserStatus;
import com.bluemoon.user.mapper.UserMapper;
import com.bluemoon.user.repository.RoleRepository;
import com.bluemoon.user.repository.UserRepository;
import com.bluemoon.user.repository.UserRoleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@PreAuthorize("hasRole('ADMIN')")
public class UserAdminService {

    private static final Set<String> BUILDING_SCOPED_ROLES = Set.of(
            AccessControlService.ROLE_MANAGER,
            AccessControlService.ROLE_ACCOUNTANT
    );

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final BuildingRepository buildingRepository;
    private final BuildingUserRoleRepository buildingUserRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    public UserAdminService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            BuildingRepository buildingRepository,
            BuildingUserRoleRepository buildingUserRoleRepository,
            PasswordEncoder passwordEncoder,
            UserMapper userMapper
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.buildingRepository = buildingRepository;
        this.buildingUserRoleRepository = buildingUserRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("Email already exists");
        }
        User user = User.create(
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.fullName().trim(),
                request.phone()
        );
        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listUsers(Pageable pageable) {
        Page<UserResponse> page = userRepository.findAll(pageable).map(userMapper::toResponse);
        return PageResponse.from(page);
    }

    @Transactional
    public UserResponse lockUser(Long targetUserId, String actorEmail) {
        lockAdminRole();
        User user = findUserOrThrow(targetUserId);
        if (user.getEmail().equalsIgnoreCase(actorEmail)) {
            throw new BadRequestException("Administrators cannot lock their own account");
        }
        protectLastAdmin(user);
        user.setStatus(UserStatus.LOCKED);
        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse unlockUser(Long targetUserId) {
        User user = findUserOrThrow(targetUserId);
        user.setStatus(UserStatus.ACTIVE);
        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public void assignRole(Long userId, AssignRoleRequest request) {
        User user = findUserOrThrow(userId);
        Role role = roleRepository.findByRoleCode(request.roleCode())
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + request.roleCode()));

        UserRoleId id = new UserRoleId(user.getUserId(), role.getRoleId());
        if (userRoleRepository.existsById(id)) {
            throw new ConflictException("User already has role " + request.roleCode());
        }
        userRoleRepository.save(new UserRole(user, role));
    }

    @Transactional
    public void revokeRole(Long userId, String roleCode) {
        if ("ADMIN".equals(roleCode)) {
            lockAdminRole();
            protectLastAdmin(findUserOrThrow(userId));
        }
        User user = findUserOrThrow(userId);
        Role role = roleRepository.findByRoleCode(roleCode)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleCode));

        UserRoleId id = new UserRoleId(user.getUserId(), role.getRoleId());
        if (!userRoleRepository.existsById(id)) {
            throw new ResourceNotFoundException("User does not have role " + roleCode);
        }
        userRoleRepository.deleteById(id);
    }

    private void lockAdminRole() {
        roleRepository.findByRoleCodeForUpdate("ADMIN")
                .orElseThrow(() -> new ResourceNotFoundException("Administrator role not found"));
    }

    private void protectLastAdmin(User user) {
        if (user.getStatus() == UserStatus.ACTIVE
                && userRoleRepository.existsByIdUserIdAndRoleRoleCode(user.getUserId(), "ADMIN")
                && userRoleRepository.countActiveUsersWithRole("ADMIN") <= 1) {
            throw new ConflictException("Cannot remove the last active administrator");
        }
    }

    @Transactional
    public void assignBuildingRole(Long userId, AssignBuildingRoleRequest request) {
        if (!BUILDING_SCOPED_ROLES.contains(request.roleCode())) {
            throw new BadRequestException("Only MANAGER and ACCOUNTANT roles can be assigned per building");
        }
        User user = findUserOrThrow(userId);
        Building building = buildingRepository.findById(request.buildingId())
                .orElseThrow(() -> new ResourceNotFoundException("Building not found"));
        Role role = roleRepository.findByRoleCode(request.roleCode())
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + request.roleCode()));

        BuildingUserRoleId id = new BuildingUserRoleId(
                building.getBuildingId(), user.getUserId(), role.getRoleId());
        if (buildingUserRoleRepository.existsById(id)) {
            throw new ConflictException("Building role already assigned");
        }
        buildingUserRoleRepository.save(new BuildingUserRole(building, user, role));
    }

    @Transactional
    public void revokeBuildingRole(Long userId, Long buildingId, String roleCode) {
        Role role = roleRepository.findByRoleCode(roleCode)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleCode));

        BuildingUserRoleId id = new BuildingUserRoleId(buildingId, userId, role.getRoleId());
        if (!buildingUserRoleRepository.existsById(id)) {
            throw new ResourceNotFoundException("Building role assignment not found");
        }
        buildingUserRoleRepository.deleteById(id);
    }

    private User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
