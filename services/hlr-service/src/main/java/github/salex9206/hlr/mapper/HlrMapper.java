package github.salex9206.hlr.mapper;

import github.salex9206.hlr.api.dto.LookupResponse;
import github.salex9206.hlr.entity.HlrSubscriber;
import org.springframework.stereotype.Component;

@Component
public class HlrMapper {

    public LookupResponse toLookupResponse(HlrSubscriber s, boolean changed) {
        return LookupResponse.builder()
                .e164(s.getE164Number())
                .imsi(s.getImsi())
                .mcc(s.getMcc())
                .mnc(s.getMnc())
                .originNetwork(s.getOriginNetwork())
                .currentNetwork(s.getCurrentNetwork())
                .mscAddress(s.getMscAddress())
                .isPorted(s.isPorted())
                .isRoaming(s.isRoaming())
                .roamingCountry(s.getRoamingCountry())
                .liveStatus(s.getLiveStatus().name())
                .location(s.getLocation())
                .fetchedAt(s.getSimulatedAt() != null ? s.getSimulatedAt() : s.getLastUpdatedAt())
                .changed(changed)
                .build();
    }
}