package github.salex9206.user.auth.api.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateRoleRequest(
        @NotBlank
        @Pattern(regexp = "USER|MODERATOR|ADMIN",
                message = "role must be USER, MODERATOR or ADMIN")
        String role
) {}
