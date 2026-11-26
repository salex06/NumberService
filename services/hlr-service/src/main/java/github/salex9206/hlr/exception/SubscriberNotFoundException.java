package github.salex9206.hlr.exception;

public class SubscriberNotFoundException extends RuntimeException {
    public SubscriberNotFoundException(String e164) {
        super("HLR subscriber not found: " + e164);
    }
}