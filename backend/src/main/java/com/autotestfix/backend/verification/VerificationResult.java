package com.autotestfix.backend.verification;

import com.autotestfix.backend.ai.AiDtos.FilePatch;

import java.util.List;

/**
 * status: VERIFIED, UNRESOLVED, NO_FAILURES or BASELINE_NOT_REPAIRABLE.
 * verifiedPatches is only filled when status is VERIFIED.
 */
public record VerificationResult(
        String status,
        String message,
        String originalRepositoryPath,
        boolean sandboxUsed,
        boolean appliedToOriginal,
        List<String> originalBackupIds,
        RunSummary before,
        RunSummary after,
        List<IterationRecord> iterations,
        List<FilePatch> verifiedPatches,
        List<String> regressionFailures,
        long totalMillis,
        String note) {
}