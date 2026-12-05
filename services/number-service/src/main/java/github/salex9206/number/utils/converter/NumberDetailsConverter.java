package github.salex9206.number.utils.converter;

import github.salex9206.number.api.dto.HlrInfo;
import github.salex9206.number.api.dto.NumberDetails;
import github.salex9206.number.api.dto.NumberSummary;
import github.salex9206.number.api.dto.ScoreInfo;
import github.salex9206.number.domain.PhoneNumber;

import java.util.List;

public class NumberDetailsConverter {
    public static NumberDetails toDetails(
            PhoneNumber n,
            List<String> tags
    ) {
        HlrInfo hlrInfo = null; // todo

        ScoreInfo scoreInfo = ScoreInfo.builder()
                .score(n.getCurrentScore() == null ? 0 : n.getCurrentScore())
                .build();

        NumberSummary summary = NumberSummary.builder()
                .id(String.valueOf(n.getId()))
                .e164(n.getE164Number())
                .numberType(n.getNumberType().toString())
                .countryCode(n.getCountryCode())
                .regionCode(n.getRegionCode())
                .currentCarrier(n.getCurrentCarrier())
                .createdBy(n.getCreatedBy().toString())
                .createdByDisplayName("")
                .createdAt(n.getCreatedAt() == null ? null : n.getCreatedAt().toString())
                .verdict(n.getCurrentVerdict().toString())

                .averageRating(n.getRatingsCount() == 0 ? 0 : 1.0 * n.getRatingSum() / n.getRatingsCount())
                .ratingCount(n.getRatingsCount())
                .myRating(0)

                .tags(tags)

                .build();

        return NumberDetails.builder()
                .commonInfo(summary)
                .hlrInfo(hlrInfo)
                .scoreInfo(scoreInfo)
                .build();
    }
}
