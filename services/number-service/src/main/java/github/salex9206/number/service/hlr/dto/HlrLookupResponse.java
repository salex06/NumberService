package github.salex9206.number.service.hlr.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record HlrLookupResponse(
        String e164,

        String imsi,
        String mcc,
        String mnc,

        String originNetwork,
        String currentNetwork,

        String mscAddress,

        boolean isPorted,

        boolean isRoaming,
        String roamingCountry,

        String liveStatus,

        String location,

        Instant fetchedAt,
        boolean changed
) {}
