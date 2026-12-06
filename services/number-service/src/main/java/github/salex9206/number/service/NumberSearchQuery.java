package github.salex9206.number.service;

import github.salex9206.number.domain.PhoneNumber;
import github.salex9206.number.domain.enums.VerdictStatus;
import github.salex9206.number.service.cursor.NumberCursor;

import java.math.BigDecimal;
import java.util.Set;

public record NumberSearchQuery(
        String search,
        Set<VerdictStatus> verdicts,
        BigDecimal ratingMin,
        BigDecimal ratingMax,
        Set<PhoneNumber.NumberType> types,
        String country,
        Set<String> tagCodes,
        SortSpec sort,
        int limit,
        NumberCursor cursor
) {}
