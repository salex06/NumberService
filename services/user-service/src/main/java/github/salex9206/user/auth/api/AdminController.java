package github.salex9206.user.auth.api;

import github.salex9206.shared.auth.principal.UserPrincipal;
import github.salex9206.user.auth.api.dto.admin.AdminUserPageResponse;
import github.salex9206.user.auth.api.dto.admin.UpdateRoleRequest;
import github.salex9206.user.auth.service.AdminUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users/admin")
@RequiredArgsConstructor
public class AdminController {
    private final AdminUserService adminUserService;

    @GetMapping
    public ResponseEntity<AdminUserPageResponse> list(
            @RequestParam(defaultValue = "0")  @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) String filter) {
        return ResponseEntity.ok(adminUserService.list(page, size, filter));
    }

    @PostMapping("/{id}/block")
    public ResponseEntity<Void> block(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        adminUserService.blockUser(principal.userId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/unblock")
    public ResponseEntity<Void> unblock(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        adminUserService.unblockUser(principal.userId(), id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/roles")
    public ResponseEntity<Void> updateRole(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRoleRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        adminUserService.updateRole(principal.userId(), id, req);
        return ResponseEntity.noContent().build();
    }
}
