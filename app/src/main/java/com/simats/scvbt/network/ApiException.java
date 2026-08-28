package com.simats.scvbt.network;

import java.util.Collections;
import java.util.Map;

public final class ApiException extends Exception {
    private final int status;
    private final Map<String, String> errors;

    public ApiException(String message, int status, Map<String, String> errors) {
        super(message);
        this.status = status;
        this.errors = errors == null ? Collections.emptyMap() : errors;
    }

    public int status() { return status; }
    public Map<String, String> errors() { return errors; }
}
