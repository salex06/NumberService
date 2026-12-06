package github.salex9206.number.service.cursor;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import github.salex9206.number.exception.InvalidCursorException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

public record NumberCursor(String sortValue, UUID id) {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public String encode() {
        try {
            String json = MAPPER.writeValueAsString(Map.of("v", sortValue, "id", id.toString()));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(json.getBytes(StandardCharsets.UTF_8));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    public static NumberCursor decode(String encoded) {
        if (encoded == null || encoded.isBlank()) return null;
        try {
            String json = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
            JsonNode node = MAPPER.readTree(json);
            return new NumberCursor(node.get("v").asText(), UUID.fromString(node.get("id").asText()));
        } catch (Exception e) {
            throw new InvalidCursorException(encoded);
        }
    }
}
