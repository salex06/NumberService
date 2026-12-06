package github.salex9206.number.service;

import github.salex9206.number.api.dto.*;
import github.salex9206.number.domain.PhoneNumber;
import github.salex9206.number.domain.PhoneNumberRating;
import github.salex9206.number.domain.Tag;
import github.salex9206.number.repository.*;
import github.salex9206.number.service.cursor.NumberCursor;
import github.salex9206.shared.auth.principal.UserPrincipal;
import jakarta.persistence.criteria.Expression;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NumberSearchService {

    private final PhoneNumberRepository numberRepository;
    private final TagRepository tagRepository;
    private final NumberTagRepository numberTagRepository;

    private final PhoneNumberRatingRepository phoneNumberRatingRepository;

    public NumberPageResponse search(NumberSearchQuery q, UserPrincipal principal) {
        // 1. Резолвим tagCodes → tagIds (один запрос)
        Set<UUID> tagIds = resolveTagIds(q.tagCodes());

        // 2. Собираем спецификацию (null-ы пропускаются)
        Specification<PhoneNumber> spec = NumberSpecifications.notDeleted();
        spec = and(spec, NumberSpecifications.e164Contains(q.search()));
        spec = and(spec, NumberSpecifications.verdictIn(q.verdicts()));
        spec = and(spec, NumberSpecifications.ratingRange(q.ratingMin(), q.ratingMax()));
        spec = and(spec, NumberSpecifications.typeIn(q.types()));
        spec = and(spec, NumberSpecifications.countryIs(q.country()));
        spec = and(spec, NumberSpecifications.hasAnyTagId(tagIds));
        spec = and(spec, cursorPredicate(q.cursor(), q.sort()));

        // 3. Сортировка
        Sort sort = toSort(q.sort());

        // 4. Fetch limit+1 → определяем hasMore
        Pageable pageable = PageRequest.of(0, q.limit() + 1, sort);
        List<PhoneNumber> rows = numberRepository.findAll(spec, pageable);
        boolean hasMore = rows.size() > q.limit();
        List<PhoneNumber> page = hasMore ? rows.subList(0, q.limit()) : rows;

        // 5. Маппинг + nextCursor
        String nextCursor = null;
        if (hasMore && !page.isEmpty()) {
            PhoneNumber last = page.getLast();
            nextCursor = new NumberCursor(extractSortValue(last, q.sort()), last.getId()).encode();
        }

        List<NumberDetails> items = page.stream()
                .map(n -> toDetails(n, principal))
                .toList();

        return new NumberPageResponse(items, nextCursor, hasMore);
    }

    /* ---------- helpers ---------- */

    private Specification<PhoneNumber> and(Specification<PhoneNumber> base,
                                           Specification<PhoneNumber> extra) {
        return extra == null ? base : base.and(extra);
    }

    private Set<UUID> resolveTagIds(Set<String> codes) {
        if (codes == null || codes.isEmpty()) return Set.of();
        return tagRepository.findByCodeIn(codes).stream()
                .map(Tag::getId).collect(Collectors.toSet());
    }

    private Sort toSort(SortSpec s) {
        return switch (s) {
            case SCORE_DESC -> Sort.by(Sort.Order.desc("currentScore"), Sort.Order.asc("id"));
            case SCORE_ASC -> Sort.by(Sort.Order.asc("currentScore"), Sort.Order.asc("id"));
            case UPDATED_AT_DESC -> Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.asc("id"));
        };
    }

    private Specification<PhoneNumber> cursorPredicate(NumberCursor cursor, SortSpec sort) {
        if (cursor == null) return null;
        return (root, query, cb) -> switch (sort) {
            case SCORE_DESC -> {
                Expression<Short> val = cb.coalesce(root.get("currentScore"), (short) -1);
                short last = Short.parseShort(cursor.sortValue());
                yield cb.or(
                        cb.lt(val, last),
                        cb.and(cb.equal(val, last), cb.greaterThan(root.get("id"), cursor.id())));
            }
            case SCORE_ASC -> {
                Expression<Short> val = cb.coalesce(root.get("currentScore"), (short) 101);
                short last = Short.parseShort(cursor.sortValue());
                yield cb.or(
                        cb.gt(val, last),
                        cb.and(cb.equal(val, last), cb.greaterThan(root.get("id"), cursor.id())));
            }
            case UPDATED_AT_DESC -> {
                Instant last = Instant.parse(cursor.sortValue());
                yield cb.or(
                        cb.lessThan(root.get("updatedAt"), last),
                        cb.and(cb.equal(root.get("updatedAt"), last),
                                cb.greaterThan(root.get("id"), cursor.id())));
            }
        };
    }

    private String extractSortValue(PhoneNumber n, SortSpec sort) {
        return switch (sort) {
            case SCORE_DESC -> String.valueOf(n.getCurrentScore() != null ? n.getCurrentScore() : -1);
            case SCORE_ASC -> String.valueOf(n.getCurrentScore() != null ? n.getCurrentScore() : 101);
            case UPDATED_AT_DESC -> n.getUpdatedAt().toString();
        };
    }

    private NumberDetails toDetails(PhoneNumber n, UserPrincipal principal) {
        var ownRating = principal == null
                ? 0
                : phoneNumberRatingRepository.findByUserIdAndNumberId(
                principal.userId(),
                n.getId()
        ).orElse(PhoneNumberRating.builder().score((short) 0).build()).getScore();

        HlrInfo hlr = HlrInfo.builder()
                .liveStatus("LIVE") // TODO
                .mcc("TODO")
                .mnc("TODO")
                .currentNetwork("TODO")
                .originalNetwork("TODO")
                .isPorted(false)
                .isRoaming(false)
                .roamingCountry("TODO")
                .location("TODO")
                .fetchedAt("TODO")
                .build();

        ScoreInfo scoreInfo = ScoreInfo.builder()
                .score(n.getCurrentScore() == null ? 0 : n.getCurrentScore())
                .verdict(n.getCurrentVerdict().toString())
                .factors(new HashMap<>())
                .calculatedAt("TODO")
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
                .myRating(ownRating)

                .tags(numberTagRepository.findTagLabelsByNumberId(n.getId()))

                .build();

        return NumberDetails.builder()
                .commonInfo(summary)
                .hlrInfo(hlr)
                .scoreInfo(scoreInfo)
                .build();
    }
}
