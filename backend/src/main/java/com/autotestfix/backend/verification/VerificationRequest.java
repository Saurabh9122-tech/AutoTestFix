package com.autotestfix.backend.verification;

/**
 * maxIterations: 1 to 5, default 3.
 * applyToOriginal: if true and the repair is VERIFIED, the patches are also applied
 * to the real repository (with backups). Default false.
 */
public record VerificationRequest(
        String repositoryPath,
        Integer maxIterations,
        Boolean applyToOriginal) {
}