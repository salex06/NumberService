package github.salex9206.user.profile.api;

import github.salex9206.user.profile.domain.UserProfile;
import github.salex9206.user.profile.service.UserProfileService;
import github.salex9206.user.shared.IProfileFacade;
import github.salex9206.user.shared.UserProfileShared;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ProfileFacade implements IProfileFacade {
    private final UserProfileService userProfileService;

    @Override
    public Optional<UserProfileShared> getProfile(UUID userId) {
        var userProfile = userProfileService.getUserProfile(userId);

        return Optional.of(convertToSharedUserProfile(userProfile));
    }

    @Override
    public void deleteUserProfile(UUID userId) {
        userProfileService.deleteUserProfile(userId);
    }

    @Override
    public boolean saveUserProfile(@Valid UserProfileShared profileShared) {
        return userProfileService.register(profileShared);
    }

    private UserProfileShared convertToSharedUserProfile(UserProfile userProfile) {
        return UserProfileShared.builder()
                .displayName(userProfile.getDisplayName())
                .avatarUrl(userProfile.getAvatarUrl())
                .bio(userProfile.getBio())
                .build();
    }
}
