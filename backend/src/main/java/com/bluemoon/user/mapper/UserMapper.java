package com.bluemoon.user.mapper;

import com.bluemoon.user.dto.RoleResponse;
import com.bluemoon.user.dto.UserResponse;
import com.bluemoon.user.entity.Role;
import com.bluemoon.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(User entity) {
        return new UserResponse(
                entity.getUserId(),
                entity.getEmail(),
                entity.getFullName(),
                entity.getPhone(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public RoleResponse toRoleResponse(Role role) {
        return new RoleResponse(
                role.getRoleId(),
                role.getRoleCode(),
                role.getRoleName(),
                role.getDescription()
        );
    }
}
