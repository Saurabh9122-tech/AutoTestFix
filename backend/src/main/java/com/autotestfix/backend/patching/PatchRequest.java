package com.autotestfix.backend.patching;

/** What to change. Lines are 1-based and inclusive. filePath is relative to the repository. */
public record PatchRequest(
        String repositoryPath,
        String filePath,
        int startLine,
        int endLine,
        String originalCode,
        String suggestedCode) {
}