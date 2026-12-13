package com.kkkxia.gtmachinetips.line.domain;

import java.util.List;

/**
 * Carries a stable error code for the UI/network and all validation errors for debugging.
 */
public final class LineValidationException extends IllegalArgumentException {

    private final String code;
    private final List<String> errors;

    public LineValidationException(String code, List<String> errors) {
        super(code + (errors == null || errors.isEmpty() ? "" : ": " + String.join(", ", errors)));
        this.code = code;
        this.errors = List.copyOf(errors == null ? List.of() : errors);
    }

    public LineValidationException(String code) {
        this(code, List.of(code));
    }

    public String code() {
        return code;
    }

    public List<String> errors() {
        return errors;
    }
}
