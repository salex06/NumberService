package github.salex9206.number.api.dto;

import java.util.List;

public record RatingsResponse(
        List<UserRatingEntry> items
) {
}
