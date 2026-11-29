package github.salex9206.number.api.dto;

import lombok.Builder;

@Builder
public record HlrInfo(
        String liveStatus,
        String mcc,
        String mnc,
        String currentNetwork,
        String originalNetwork,
        boolean isPorted,
        boolean isRoaming,
        String roamingCountry,
        String location,
        String fetchedAt
) {
}
