package github.salex9206.number.service.hlr.dto;

import java.time.Instant;

public record HlrData(
        String liveStatus,
        String mcc,
        String mnc,
        String currentNetwork,
        String originNetwork,
        boolean isPorted,
        boolean isRoaming,
        String roamingCountry,
        String location,
        Instant fetchedAt
) {
    public static HlrData from(HlrLookupResponse r) {
        return new HlrData(
                r.liveStatus(), r.mcc(), r.mnc(),
                r.currentNetwork(), r.originNetwork(),
                r.isPorted(), r.isRoaming(), r.roamingCountry(),
                r.location(), r.fetchedAt());
    }
}
