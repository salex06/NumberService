package github.salex9206.number.exception;

import java.util.Set;

public class UnknownTagException extends RuntimeException {
    private final Set<String> unknownCodes;
    public UnknownTagException(Set<String> codes) {
        super("Unknown tag codes: " + codes);
        this.unknownCodes = codes;
    }
    public Set<String> getUnknownCodes() { return unknownCodes; }
}
