package github.salex9206.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import github.salex9206.api.dto.comment.AddCommentRequest;
import github.salex9206.api.dto.comment.CommentResponse;
import github.salex9206.api.dto.comment.EditCommentRequest;
import github.salex9206.api.dto.common.PageResponse;
import github.salex9206.domain.Comment;
import github.salex9206.exception.CommentNotFoundException;
import github.salex9206.mapper.CommentMapper;
import github.salex9206.repository.CommentRepository;
import github.salex9206.shared.auth.principal.UserPrincipal;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final CommentMapper mapper;

    @Transactional
    public PageResponse<CommentResponse> list(UUID numberId, int page, int size, String sort) {
        Sort s = parseSort(sort);
        Page<Comment> result = commentRepository.findByNumberId(numberId, PageRequest.of(page, size, s));
        return PageResponse.of(result.map(mapper::toResponse));
    }

    @Transactional
    public List<CommentResponse> listByUser(UUID userId) {
        var comments = commentRepository.findByUserId(userId);

        return comments.stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public CommentResponse add(UUID numberId, AddCommentRequest req, UserPrincipal principal) {
        Comment comment = Comment.builder()
                .id(UUID.randomUUID())
                .numberId(numberId)
                .userId(principal.userId())
                .authorDisplayName(resolveDisplayName(principal))
                .authorAvatarUrl(principal.avatarUrl())
                .text(req.text().trim())
                .build();
        commentRepository.save(comment);

        return mapper.toResponse(comment);
    }

    @Transactional
    public CommentResponse edit(UUID commentId, EditCommentRequest req, UserPrincipal principal) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new CommentNotFoundException(commentId));

        if (!isOwner(comment, principal)) {
            throw new AccessDeniedException("Нельзя редактировать чужой комментарий");
        }

        comment.setText(req.text().trim());
        commentRepository.save(comment);

        return mapper.toResponse(comment);
    }

    @Transactional
    public void delete(UUID commentId, UserPrincipal principal) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new CommentNotFoundException(commentId));

        boolean isOwner = isOwner(comment, principal);
        boolean isModeratorPlus = principal.roles().contains("MODERATOR")
                || principal.roles().contains("ADMIN");
        if (!isOwner && !isModeratorPlus) {
            throw new AccessDeniedException("Нельзя удалить чужой комментарий");
        }

        commentRepository.delete(comment);
    }

    /* ---------- helpers ---------- */

    private boolean isOwner(Comment c, UserPrincipal p) {
        return c.getUserId() != null && c.getUserId().equals(p.userId());
    }

    private String resolveDisplayName(UserPrincipal p) {
        if (p.displayName() != null && !p.displayName().isBlank()) return p.displayName();
        if (p.username() != null && !p.username().isBlank()) return p.username();
        return "user_" + p.userId();
    }

    private Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) return Sort.by(Sort.Direction.DESC, "updatedAt");
        String[] parts = sort.split(":");
        String field = parts[0];
        Sort.Direction dir = parts.length > 1 && "asc".equalsIgnoreCase(parts[1])
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        // whitelist: updatedAt | createdAt
        if (!field.equals("updatedAt") && !field.equals("createdAt")) {
            field = "updatedAt";
        }
        return Sort.by(dir, field);
    }
}
