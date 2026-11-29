package github.salex9206.user.auth.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
public record TokenResponse(
    String accessToken,
    String avatarUrl,
    String displayName,
    String username
)
{}
