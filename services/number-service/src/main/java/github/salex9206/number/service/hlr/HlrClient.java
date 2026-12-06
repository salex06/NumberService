package github.salex9206.number.service.hlr;

import github.salex9206.number.service.hlr.dto.HlrData;
import github.salex9206.number.service.hlr.dto.HlrLookupRequest;
import github.salex9206.number.service.hlr.dto.HlrLookupResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Optional;

@Component
@Slf4j
public class HlrClient {

    private final RestClient restClient;

    public HlrClient() {
        this.restClient = RestClient.builder()
                .baseUrl("http://hlr-service:8080")
                .requestFactory(clientHttpRequestFactory())
                .build();
    }

    public Optional<HlrData> lookup(String e164, boolean forceRefresh) {
        try {
            HlrLookupResponse resp = restClient.post()
                    .uri("/api/hlr/lookup")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new HlrLookupRequest(e164, forceRefresh))
                    .retrieve()
                    .body(HlrLookupResponse.class);

            if (resp == null) {
                log.warn("HLR returned empty body for {}", mask(e164));
                return Optional.empty();
            }
            return Optional.of(HlrData.from(resp));
        } catch (Exception e) {
            log.warn("HLR lookup failed for {}: {}", mask(e164), e.getMessage());
            return Optional.empty();
        }
    }


    private ClientHttpRequestFactory clientHttpRequestFactory() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(2000));
        factory.setReadTimeout(3000);
        return factory;
    }

    private static String mask(String e164) {
        if (e164 == null || e164.length() < 8) return "***";
        return e164.substring(0, 5) + "***" + e164.substring(e164.length() - 4);
    }
}
