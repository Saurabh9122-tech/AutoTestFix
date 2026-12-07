package com.autotestfix.backend.ai;

import com.autotestfix.backend.localization.SuspiciousLocation;

import java.util.List;

/** Request and response shapes of the Python AI service. Field names match its JSON exactly. */
public final class AiDtos {

    private AiDtos() {
    }

    /** Body for both /diagnose and /patch. */
    public record AiRequest(
            String testClass,
            String testMethod,
            String exceptionType,
            String exceptionMessage,
            List<String> stackTrace,
            List<SuspiciousLocation> suspects) {
    }

    public record DiagnosisResponse(
            String source,
            String category,
            String rootCause,
            String explanation,
            String suggestedFix,
            String confidence,
            String suspectFile,
            String suspectMethod,
            List<String> notes) {
    }

    public record FilePatch(
            String filePath,
            String className,
            String methodName,
            int startLine,
            int endLine,
            String originalCode,
            String suggestedCode,
            String explanation) {
    }

    public record PatchResponse(
            String source,
            String status,
            String confidence,
            String explanation,
            List<FilePatch> patches,
            List<String> filesAffected,
            List<String> notes) {
    }
}