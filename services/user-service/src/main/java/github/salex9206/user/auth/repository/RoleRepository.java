package github.salex9206.user.auth.repository;

import github.salex9206.user.auth.domain.UserRole;
import github.salex9206.user.auth.security.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface RoleRepository extends JpaRepository<UserRole, UUID> {
    @Query("SELECT ur FROM UserRole ur WHERE ur.id.userId IN :userIds")
    List<UserRole> findByUserIds(@Param("userIds") Collection<UUID> userIds);

    @Query("SELECT ur FROM UserRole ur WHERE ur.id.userId = :userId")
    UserRole findByUserId(@Param("userId") UUID userId);

    @Query("SELECT COUNT(ur) FROM UserRole ur WHERE ur.id.role = :role")
    long countByRole(@Param("role") Role role);

    @Modifying
    @Query("DELETE FROM UserRole ur WHERE ur.id.userId = :userId")
    void deleteByIdUserId(UUID userId);
}
