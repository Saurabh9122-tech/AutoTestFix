package com.autotestfix.backend.patching;

public record RollbackRequest(String repositoryPath, String backupId) {
}