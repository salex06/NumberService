package github.salex9206.number.repository;

import github.salex9206.number.domain.NumberTag;
import github.salex9206.number.domain.PhoneNumber;
import github.salex9206.number.domain.enums.VerdictStatus;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class NumberSpecifications {

    private NumberSpecifications() {}

    /** Только не удалённые номера — базовый фильтр для публичного API. */
    public static Specification<PhoneNumber> notDeleted() {
        return (root, q, cb) -> cb.notEqual(root.get("status"), PhoneNumber.NumberStatus.DELETED);
    }

    /** Поиск по подстроке в e164. */
    public static Specification<PhoneNumber> e164Contains(String search) {
        if (search == null || search.isBlank()) return null;
        String pattern = "%" + search.trim() + "%";
        return (root, q, cb) -> cb.like(root.get("e164Number"), pattern);
    }

    public static Specification<PhoneNumber> verdictIn(Set<VerdictStatus> verdicts) {
        if (verdicts == null || verdicts.isEmpty()) return null;
        return (root, q, cb) -> root.get("currentVerdict").in(verdicts);
    }

    /** avg = ratingSum / ratingsCount; 0, если оценок нет. */
    public static Specification<PhoneNumber> ratingRange(BigDecimal min, BigDecimal max) {
        if (min == null && max == null) return null;
        return (root, q, cb) -> {
            @SuppressWarnings("unchecked")
            Expression<BigDecimal> quot = (Expression<BigDecimal>) (Expression<?>) cb.quot(
                    root.get("ratingSum").as(BigDecimal.class),
                    cb.nullif(root.get("ratingsCount").as(BigDecimal.class), BigDecimal.ZERO)
            );
            Expression<BigDecimal> avg = cb.coalesce(quot, BigDecimal.ZERO);

            List<Predicate> preds = new ArrayList<>(2);
            if (min != null) preds.add(cb.greaterThanOrEqualTo(avg, min));
            if (max != null) preds.add(cb.lessThanOrEqualTo(avg, max));
            return cb.and(preds.toArray(Predicate[]::new));
        };
    }

    public static Specification<PhoneNumber> typeIn(Set<PhoneNumber.NumberType> types) {
        if (types == null || types.isEmpty()) return null;
        return (root, q, cb) -> root.get("numberType").in(types);
    }

    public static Specification<PhoneNumber> countryIs(String country) {
        if (country == null || country.isBlank()) return null;
        return (root, q, cb) -> cb.equal(root.get("regionCode"), country.toUpperCase());
    }

    /** Хотя бы один из перечисленных tagId. */
    public static Specification<PhoneNumber> hasAnyTagId(Set<UUID> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) return null;
        return (root, query, cb) -> {
            Subquery<UUID> sub = query.subquery(UUID.class);
            Root<NumberTag> nt = sub.from(NumberTag.class);
            sub.select(nt.get("id").get("numberId"))
                    .where(
                            cb.equal(nt.get("id").get("numberId"), root.get("id")),
                            nt.get("id").get("tagId").in(tagIds));
            return cb.exists(sub);
        };
    }
}
