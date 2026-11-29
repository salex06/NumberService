package github.salex9206.api;

import github.salex9206.api.dto.comment.AddCommentRequest;
import github.salex9206.api.dto.comment.CommentResponse;
import github.salex9206.api.dto.comment.EditCommentRequest;
import github.salex9206.api.dto.common.PageResponse;
import github.salex9206.service.CommentService;
import github.salex9206.shared.auth.principal.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/api/comments/by-number/{numberId}")
    public ResponseEntity<PageResponse<CommentResponse>> list(
            @PathVariable UUID numberId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "updatedAt:desc") String sort) {
        return ResponseEntity.ok(commentService.list(numberId, page, size, sort));
    }

    @GetMapping("/api/comments/by-user")
    public ResponseEntity<List<CommentResponse>> listByUser(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(commentService.listByUser(principal.userId()));
    }

    @PostMapping("/api/comments/by-number/{numberId}")
    public ResponseEntity<CommentResponse> add(
            @PathVariable UUID numberId,
            @Valid @RequestBody AddCommentRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        CommentResponse resp = commentService.add(numberId, req, principal);
        return ResponseEntity
                .created(URI.create("/api/comments/" + resp.id()))
                .body(resp);
    }

    @PutMapping("/api/comments/{id}")
    public ResponseEntity<CommentResponse> edit(
            @PathVariable UUID id,
            @Valid @RequestBody EditCommentRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(commentService.edit(id, req, principal));
    }

    @DeleteMapping("/api/comments/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        commentService.delete(id, principal);
        return ResponseEntity.noContent().build();
    }
}
