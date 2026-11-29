package github.salex9206.number.api;

import github.salex9206.number.api.dto.tag.*;
import github.salex9206.number.service.TagService;
import github.salex9206.shared.auth.principal.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    /* ---------- Public ---------- */

    @GetMapping("/api/tags")
    public ResponseEntity<TagListResponse> list() {
        return ResponseEntity.ok(new TagListResponse(tagService.getAll()));
    }

    /* ---------- Number tags (MODERATOR+) ---------- */

    @PutMapping("/api/numbers/{numberId}/tags")
    public ResponseEntity<Void> setNumberTags(
            @PathVariable UUID numberId,
            @Valid @RequestBody SetTagsRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        tagService.setNumberTags(numberId, req, principal.userId());
        return ResponseEntity.noContent().build();
    }

    /* ---------- Admin CRUD (ADMIN) ---------- */

    @PostMapping("/api/tags/admin")
    public ResponseEntity<TagResponse> create(@Valid @RequestBody CreateTagRequest req) {
        TagResponse resp = tagService.create(req);
        return ResponseEntity.created(URI.create("/api/v1/tags/" + resp.id())).body(resp);
    }

    @PutMapping("/api/tags/{id}/admin")
    public ResponseEntity<TagResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTagRequest req) {
        return ResponseEntity.ok(tagService.update(id, req));
    }

    @DeleteMapping("/api/tags/{id}/admin")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        tagService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
