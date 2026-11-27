package github.salex9206.user.auth.api;

import github.salex9206.shared.auth.principal.UserPrincipal;
import github.salex9206.user.auth.api.dto.DeleteUserRequest;
import github.salex9206.user.auth.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @DeleteMapping("/api/user/me")
    public ResponseEntity<?> deleteUser(
            @RequestBody DeleteUserRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    )
    {
        userService.deleteUser(principal.userId(), request);

        return new ResponseEntity<>(HttpStatus.OK);
    }
}
