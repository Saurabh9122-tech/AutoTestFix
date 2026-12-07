package com.autotestfix.backend.patching;

/** The file no longer matches what the patch expects (maps to HTTP 409). */
public class PatchConflictException extends RuntimeException {

    public PatchConflictException(String message) {
        super(message);
    }
}