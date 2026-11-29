package github.salex9206.mapper;

import github.salex9206.api.dto.comment.CommentResponse;
import github.salex9206.domain.Comment;
import org.springframework.stereotype.Component;

@Component
public class CommentMapper {
    public CommentResponse toResponse(Comment c) {
        return new CommentResponse(
                c.getId(),
                c.getNumberId(),
                c.getUserId(),
                c.getAuthorDisplayName(),
                c.getAuthorAvatarUrl(),
                c.getText(),
                c.getCreatedAt(),
                c.getUpdatedAt());
    }
}
