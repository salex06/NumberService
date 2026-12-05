package github.salex9206.user.auth.domain;

import github.salex9206.user.auth.security.UserStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Getter
@Setter
@Table(name = "users")
@NoArgsConstructor
public class User {
    @Id
    private UUID id;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false, length = 64) // TODO: avoid magic number
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private UserStatus status;
}
