package github.salex9206.user.profile.api.dto;

public record UpdateUserProfileRequest(
        String displayName,
        String avatarUrl,
        String bio
) {
}
