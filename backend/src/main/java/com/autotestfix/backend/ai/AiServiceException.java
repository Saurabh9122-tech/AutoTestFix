package com.autotestfix.backend.ai;

/** Thrown when the Python AI service cannot be reached or returns an invalid answer. */
public class AiServiceException extends RuntimeException {

    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}