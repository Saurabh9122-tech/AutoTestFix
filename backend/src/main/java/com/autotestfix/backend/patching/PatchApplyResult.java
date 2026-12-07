package com.autotestfix.backend.patching;

/** status is APPLIED or ROLLED_BACK. A refused patch throws instead (see the controller). */
public record PatchApplyResult(
        String status,
        String message,
        String repositoryPath,
        String filePath,
        int startLine,
        int endLine,
        String backupId,
        String backupLocation) {
}