package github.salex9206.user.profile.service;

import github.salex9206.user.profile.api.dto.UpdateUserProfileRequest;
import github.salex9206.user.profile.domain.UserProfile;
import github.salex9206.user.profile.exception.UserProfileNotFoundException;
import github.salex9206.user.profile.repository.UserProfileRepository;
import github.salex9206.user.shared.UserProfileShared;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserProfileService {
    private final UserProfileRepository profileRepository;

    public UserProfile getUserProfile(UUID userId) {
        return getUserOrThrowNotFound(userId);
    }

    public boolean updateUserProfile(UUID userId, UpdateUserProfileRequest req) {
        final String displayName = req.displayName();
        final String avatarUrl = req.avatarUrl();
        final String bio = req.bio();

        UserProfile profile = getUserOrThrowNotFound(userId);

        if (displayName != null)
            profile.setDisplayName(displayName);
        if (avatarUrl != null)
            profile.setAvatarUrl(avatarUrl);
        if (bio != null)
            profile.setBio(bio);

        profileRepository.save(profile);
        return true;
    }

    public void anonymizeUserProfile(UUID userId) {
        UserProfile profile = getUserOrThrowNotFound(userId);
        profile.setDisplayName("deleted_" + String.valueOf(userId).substring(0, 10) + "...");
        profile.setAvatarUrl("");
        profile.setBio("");

        profileRepository.save(profile);
    }

    public boolean register(@Valid UserProfileShared profileShared) {
        UserProfile profile = convertToUserProfile(profileShared);
        profileRepository.save(profile);

        return true;
    }

    private UserProfile getUserOrThrowNotFound(UUID userId) {
        return profileRepository.findById(userId).orElseThrow(
                () -> new UserProfileNotFoundException("Профиль пользователя не найден")
        );
    }

    private UserProfile convertToUserProfile(UserProfileShared profileShared) {
        UserProfile profile = new UserProfile();
        profile.setUserId(profileShared.getUserId());
        profile.setDisplayName(profileShared.getDisplayName());
        profile.setAvatarUrl(profileShared.getAvatarUrl());
        profile.setBio(profileShared.getBio());

        return profile;
    }
}
