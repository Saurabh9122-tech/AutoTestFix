package com.autotestfix.backend.verification;

/** Another verification is already running (maps to HTTP 409). */
public class VerificationBusyException extends RuntimeException {

    public VerificationBusyException(String message) {
        super(message);
    }
}