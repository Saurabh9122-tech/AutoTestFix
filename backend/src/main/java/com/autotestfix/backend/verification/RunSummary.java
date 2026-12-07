package com.autotestfix.backend.verification;

import java.util.List;

/** A short summary of one Maven test run. failedTests are "Class.method" names. */
public record RunSummary(
        String executionStatus,
        String category,
        int testsRun,
        int passed,
        int failures,
        int errors,
        long durationMillis,
        List<String> failedTests) {
}