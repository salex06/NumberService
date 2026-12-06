package github.salex9206.number.service;

public enum SortSpec {
    SCORE_DESC, SCORE_ASC, UPDATED_AT_DESC;

    public static SortSpec fromString(String s) {
        if (s == null) return SCORE_DESC;
        return switch (s) {
            case "score:asc"       -> SCORE_ASC;
            case "updatedAt:desc"  -> UPDATED_AT_DESC;
            default                -> SCORE_DESC;   // safety fallback
        };
    }
}
