package github.salex9206.number.api.dto;

import java.util.List;

public record NumberPageResponse(
        List<NumberDetails> items,
        String nextCursor,
        boolean hasMore
) {}