package github.salex9206.number.api.dto.tag;

import java.util.UUID;

public record TagResponse(UUID id, String code, String label, int weight) {}
