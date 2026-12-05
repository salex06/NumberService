package github.salex9206.user.auth.service;

import github.salex9206.shared.auth.principal.UserPrincipal;
import github.salex9206.user.auth.api.dto.DeleteUserRequest;
import github.salex9206.user.auth.api.dto.RegistrationRequest;
import github.salex9206.user.auth.api.dto.RegistrationResponse;
import github.salex9206.user.auth.domain.User;
import github.salex9206.user.auth.domain.UserRole;
import github.salex9206.user.auth.domain.UserRoleId;
import github.salex9206.user.auth.exception.SelfActionForbiddenException;
import github.salex9206.user.auth.exception.UserAlreadyExistsException;
import github.salex9206.user.auth.exception.UserSavingException;
import github.salex9206.user.auth.exception.WrongPasswordException;
import github.salex9206.user.auth.repository.RoleRepository;
import github.salex9206.user.auth.repository.UserRepository;
import github.salex9206.user.auth.security.Role;
import github.salex9206.user.auth.security.UserStatus;
import github.salex9206.user.shared.IProfileFacade;
import github.salex9206.user.shared.UserProfileShared;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final IProfileFacade profileFacade;

    // SOFT-DELETE
    public void deleteUser(UserPrincipal principal, DeleteUserRequest request) {
        final var userId = principal.userId();
        var user = userRepository.findById(userId);
        if (user.isEmpty()) return;

        var currentPassword = user.get().getPasswordHash();
        if (!passwordEncoder.matches(request.password(), currentPassword))
            throw new WrongPasswordException("Некорректный пароль");

        if (principal.roles().contains("ADMIN"))
            throw new SelfActionForbiddenException("Администратор не может удалить себя");

        profileFacade.softDelete(principal.userId());
        user.get().setStatus(UserStatus.DELETED);
        userRepository.save(user.get());
    }

    @Transactional
    public RegistrationResponse register(RegistrationRequest request) {
        final String email = request.getEmail();
        final String username = request.getUsername();
        final String password = request.getPassword();
        final RegistrationRequest.ProfileInfo profileInfo = request.getProfile();

        // Check for duplicate username
        if (userRepository.existsByUsername(username))
            throw new UserAlreadyExistsException(String.format("Имя пользователя %s уже занято", username));

        // Hash password
        String hashedPassword = passwordEncoder.encode(password);

        // Generate User id
        UUID id = UUID.randomUUID();

        // Create new User
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setUsername(username);
        user.setPasswordHash(hashedPassword);
        user.setStatus(UserStatus.ACTIVE);

        UserRole role = UserRole.builder()
                .id(new UserRoleId(user.getId(), Role.USER))
                .grantedAt(Instant.now())
                .build();

        // Save user and user profile
        userRepository.save(user);
        if (!profileFacade.saveUserProfile(convertToUserProfile(user.getId(), profileInfo)))
            throw new UserSavingException(
                    String.format("Не удалось сохранить пользователя %s", username)
            );
        roleRepository.save(role);


        return RegistrationResponse.builder()
                .userId(id)
                .build();
    }

    private UserProfileShared convertToUserProfile(UUID userId, RegistrationRequest.ProfileInfo profileInfo) {
        return UserProfileShared.builder()
                .userId(userId)
                .displayName(profileInfo.getDisplayName())
                .avatarUrl(profileInfo.getAvatarUrl())
                .bio(profileInfo.getBio())
                .build();
    }
}
