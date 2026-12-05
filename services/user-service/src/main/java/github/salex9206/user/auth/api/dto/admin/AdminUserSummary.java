package github.salex9206.user.auth.api.dto.admin;

import java.util.UUID;

public record AdminUserSummary(
        UUID userId,
        String displayName,
        String username,
        String email,
        String status,        // ACTIVE | BLOCKED | DELETED
        String role           // USER | MODERATOR | ADMIN (primary — старший из набора)
) {}

