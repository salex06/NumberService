package github.salex9206.user.profile.api;

import github.salex9206.shared.auth.principal.UserPrincipal;
import github.salex9206.user.profile.api.dto.UpdateUserProfileRequest;
import github.salex9206.user.profile.api.dto.UserProfileDto;
import github.salex9206.user.profile.domain.UserProfile;
import github.salex9206.user.profile.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Slf4j
public class ProfileController {
    private final UserProfileService userProfileService;

    @GetMapping("/api/profile/me")
    public ResponseEntity<?> getMyProfile(@AuthenticationPrincipal UserPrincipal principal) {
        log.info("/api/profile/me: userId - {}", principal.userId());
        var resp = userProfileService.getUserProfile(principal.userId());

        return new ResponseEntity<>(
                convertToUserProfileDto(resp), HttpStatus.OK
        );
    }

    @PatchMapping("/api/profile/me")
    public ResponseEntity<?> updateMyProfile(
            @RequestBody UpdateUserProfileRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    )
    {
        boolean res = userProfileService.updateUserProfile(principal.userId(), request);

        return new ResponseEntity<>((!res ? HttpStatus.BAD_REQUEST : HttpStatus.NO_CONTENT));
    }

    private UserProfileDto convertToUserProfileDto(UserProfile profile) {
        return UserProfileDto.builder()
                .displayName(profile.getDisplayName())
                .avatarUrl(profile.getAvatarUrl())
                .bio(profile.getBio())
                .build();
    }
}
