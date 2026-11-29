package github.salex9206.number.api.dto;

import lombok.Builder;

@Builder
public record NumberDetails(
        NumberSummary commonInfo,
        HlrInfo hlrInfo,
        ScoreInfo scoreInfo
)
{ }
