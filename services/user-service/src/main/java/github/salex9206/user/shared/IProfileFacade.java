package github.salex9206.user.shared;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public interface IProfileFacade {
    Optional<UserProfileShared> getProfile(UUID userId);
    void deleteUserProfile(UUID userId);
    boolean saveUserProfile(UserProfileShared profile);
}
