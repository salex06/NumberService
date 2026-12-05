package github.salex9206.user.auth.repository;

import github.salex9206.user.auth.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findUserByUsername(String username);

    boolean existsByUsername(String username);

    @Query("""
    SELECT u FROM User u
    WHERE LOWER(u.username) LIKE :q
       OR LOWER(u.email)    LIKE :q
    """)
    Page<User> search(@Param("q") String q, Pageable pageable);
}
