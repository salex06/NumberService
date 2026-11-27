package github.salex9206.user.auth.api.dto;

import jakarta.validation.constraints.NotBlank;

public record DeleteUserRequest(@NotBlank String password) {
}
