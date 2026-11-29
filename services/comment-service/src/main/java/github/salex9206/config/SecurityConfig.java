package github.salex9206.config;

import github.salex9206.shared.auth.principal.UserPrincipalConverter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
@Import(UserPrincipalConverter.class)
public class SecurityConfig {
    private final UserPrincipalConverter userPrincipalConverter;

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/comments/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/comments/**").permitAll()//.hasAnyRole("USER", "MODERATOR", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/comments/*").permitAll()//.hasAnyRole("USER", "MODERATOR", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/comments/*").permitAll()//.hasAnyRole("USER", "MODERATOR", "ADMIN")
                        .requestMatchers("/actuator/health", "/actuator/prometheus").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(jwt -> jwt.jwtAuthenticationConverter(
                        userPrincipalConverter.customJwtAuthenticationConverter())))
                .build();
    }
}
