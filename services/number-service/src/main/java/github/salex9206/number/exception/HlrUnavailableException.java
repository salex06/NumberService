package github.salex9206.number.exception;

public class HlrUnavailableException extends RuntimeException {
    public HlrUnavailableException(String e164, Throwable cause) {
        super("HLR unavailable for " + mask(e164), cause);
    }

    private static String mask(String e164) {
        if (e164 == null || e164.length() < 8) return "***";
        return e164.substring(0, 5) + "***" + e164.substring(e164.length() - 4);
    }
}