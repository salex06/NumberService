package github.salex9206.user.profile.api.dto;

import lombok.Builder;

@Builder
public record UserProfileDto(
        String displayName,
        String avatarUrl,
        String bio
) {
}
