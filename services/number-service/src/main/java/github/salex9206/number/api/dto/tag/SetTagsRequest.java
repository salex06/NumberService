package github.salex9206.number.api.dto.tag;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record SetTagsRequest(
        @NotNull @Size(max = 20)
        Set<@NotBlank @Size(max = 50) String> codes
) {}
