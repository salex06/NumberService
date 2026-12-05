package github.salex9206.user.auth.service;

import github.salex9206.shared.auth.token.properties.JwtProperties;
import github.salex9206.user.auth.api.dto.TokenRequest;
import github.salex9206.user.auth.api.dto.TokenResponse;
import github.salex9206.user.auth.exception.UserBlockedException;
import github.salex9206.user.auth.exception.UserDeletedException;
import github.salex9206.user.auth.repository.RoleRepository;
import github.salex9206.user.auth.repository.UserRepository;
import github.salex9206.user.auth.security.JwtService;
import github.salex9206.user.auth.security.Role;
import github.salex9206.user.auth.security.UserStatus;
import github.salex9206.user.shared.IProfileFacade;
import github.salex9206.user.shared.UserProfileShared;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class TokenService {
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final IProfileFacade profileFacade;

    public TokenResponse generateToken(TokenRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

        var user = userRepository.findUserByUsername(request.getUsername())
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + request.getUsername()));
        var userProfile = profileFacade.getProfile(user.getId());

        if (user.getStatus() == UserStatus.BLOCKED)
            throw new UserBlockedException("Пользователь " + request.getUsername() + " заблокирован");
        if (user.getStatus() == UserStatus.DELETED)
            throw new UserDeletedException("Аккаунт пользователя " + request.getUsername() + " удалён навсегда");

        Map<String, Object> claims = new HashMap<>();
        claims.put("username", user.getUsername());
        claims.put("displayName", userProfile.map(UserProfileShared::getDisplayName).orElse(""));
        claims.put("avatarUrl", userProfile.map(UserProfileShared::getAvatarUrl).orElse(""));
        claims.put("roles", List.of(roleRepository.findByUserId(user.getId()).getId().getRole().name()));

        String token = jwtService.createToken(
            claims,
            String.valueOf(user.getId())
        );

        return TokenResponse.builder()
                .accessToken(token)
                .username(request.getUsername())
                .displayName(userProfile.get().getDisplayName())
                .avatarUrl(userProfile.get().getAvatarUrl())
                .build();
    }
}
