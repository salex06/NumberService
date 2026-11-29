package github.salex9206.number.api.dto.tag;

import jakarta.validation.constraints.*;

public record CreateTagRequest(
        @NotBlank @Size(max = 50)
        @Pattern(regexp = "^[A-Z][A-Z0-9_]*$",
                message = "code must start with a letter and contain only A-Z, 0-9, _")
        String code,

        @NotBlank @Size(max = 100)
        String label,

        @Min(0) @Max(50)
        int weight
) {}
