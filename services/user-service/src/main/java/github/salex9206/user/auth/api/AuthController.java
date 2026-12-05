package github.salex9206.user.auth.api;

import github.salex9206.shared.web.error.ErrorResponse;
import github.salex9206.user.auth.api.dto.RegistrationRequest;
import github.salex9206.user.auth.api.dto.RegistrationResponse;
import github.salex9206.user.auth.api.dto.TokenRequest;
import github.salex9206.user.auth.api.dto.TokenResponse;
import github.salex9206.user.auth.service.TokenService;
import github.salex9206.user.auth.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Аутентификация и выдача токенов")
public class AuthController {
    private final TokenService tokenService;
    private final UserService userService;

    @Operation(
            summary = "Получить JWT по логину и паролю",
            description = "Проверяет credentials и возвращает access-токен. ",
            security = {}
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Токен успешно выдан",
                    content = @Content(schema = @Schema(implementation = TokenResponse.class))),
            @ApiResponse(responseCode = "400", description = "Некорректный запрос (пустые поля)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Неверный логин или пароль",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/api/auth/login")
    public ResponseEntity<?> login(@Valid @RequestBody TokenRequest loginRequest) {
        TokenResponse resp = tokenService.generateToken(loginRequest);

        return new ResponseEntity<>(resp, HttpStatus.OK);
    }

    @Operation(
            summary = "Зарегистрировать пользователя",
            description = "Получает данные пользователя, проверяет уникальность и сохраняет в БД",
            security = {}
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Пользователь успешно зарегистрирован",
                    content = @Content(schema = @Schema(implementation = RegistrationRequest.class))),
            @ApiResponse(responseCode = "400", description = "Некорректный запрос (пустые поля)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/api/auth/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegistrationRequest registrationRequest) {
        log.info("LOL, register!!!!!!!!!!!!!!");
        RegistrationResponse resp = userService.register(registrationRequest);
        return new ResponseEntity<>(resp, HttpStatus.CREATED);
    }
}
