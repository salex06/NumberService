package github.salex9206.number.api.dto;

import lombok.Builder;

import java.util.List;

@Builder
public record NumberSummary(
    String id,
    String e164,
    String numberType,
    String countryCode,
    String regionCode,
    String currentCarrier,
    String createdBy,
    String createdByDisplayName,
    String createdAt,
    String verdict,

    double averageRating,
    int ratingCount,
    int myRating,

    List<String> tags
)
{ }
