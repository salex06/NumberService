package github.salex9206.hlr.exception;

public class UnsupportedCountryException extends RuntimeException {
    public UnsupportedCountryException(String e164) {
        super("Cannot generate HLR profile: unsupported country for " + e164);
    }
}