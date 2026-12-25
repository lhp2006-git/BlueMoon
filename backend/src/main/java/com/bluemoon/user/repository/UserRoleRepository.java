package com.bluemoon.user.repository;

import com.bluemoon.user.entity.UserRole;
import com.bluemoon.user.entity.UserRoleId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserRoleRepository extends JpaRepository<UserRole, UserRoleId> {

    @EntityGraph(attributePaths = "role")
    List<UserRole> findByIdUserId(Long userId);

    boolean existsByIdUserIdAndRoleRoleCode(Long userId, String roleCode);

    @Query("select count(ur) from UserRole ur where ur.role.roleCode = :role and ur.user.status = com.bluemoon.user.entity.UserStatus.ACTIVE")
    long countActiveUsersWithRole(@Param("role") String role);
}
