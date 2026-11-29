package github.salex9206.api.dto.comment;

import java.time.Instant;
import java.util.UUID;

public record CommentResponse(
        UUID id,
        UUID numberId,
        UUID authorId,
        String authorDisplayName,
        String authorAvatarUrl,
        String text,
        Instant createdAt,
        Instant updatedAt
) {}

