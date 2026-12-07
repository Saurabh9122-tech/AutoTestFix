package com.autotestfix.backend.verification;

/**
 * One repair attempt.
 * outcome: KEPT, REJECTED_NO_IMPROVEMENT, NO_PATCH or APPLY_FAILED.
 */
public record IterationRecord(
        int iteration,
        String outcome,
        String note,
        String testClass,
        String testMethod,
        String diagnosisCategory,
        String patchSource,
        String filePath,
        int startLine,
        int endLine,
        String originalCode,
        String suggestedCode,
        RunSummary before,
        RunSummary after) {
}