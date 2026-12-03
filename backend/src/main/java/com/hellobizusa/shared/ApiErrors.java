package com.hellobizusa.shared;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Small helpers so every module returns the same error shape (RFC 7807 problem details). */
public final class ApiErrors {
    private ApiErrors() {}

    public static ResponseStatusException notFound(String what) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " not found");
    }
    public static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
    public static ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }
    public static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
    public static ResponseStatusException tooMany(String message) {
        return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, message);
    }
    /** The owner must confirm fresh email + phone codes before this action (frontend opens the code screen). */
    public static final String VERIFY_REQUIRED = "VERIFY_REQUIRED";

    public static ResponseStatusException verifyRequired() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, VERIFY_REQUIRED);
    }

    /** A service we depend on (e.g. the AI provider) is down or refusing calls right now. */
    public static ResponseStatusException unavailable(String message) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, message);
    }

    public static ResponseStatusException paymentRequired(String message) {
        return new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, message);
    }
}
