package com.autotestfix.backend.verification;

import com.autotestfix.backend.ai.AiDtos.AiRequest;
import com.autotestfix.backend.ai.AiDtos.DiagnosisResponse;
import com.autotestfix.backend.ai.AiDtos.FilePatch;
import com.autotestfix.backend.ai.AiDtos.PatchResponse;
import com.autotestfix.backend.ai.AiServiceClient;
import com.autotestfix.backend.analysis.TestAnalysisResult;
import com.autotestfix.backend.analysis.TestFailureAnalysisService;
import com.autotestfix.backend.analysis.TestFailureAnalysisService.AnalysisReport;
import com.autotestfix.backend.localization.FaultLocalizationResult;
import com.autotestfix.backend.localization.FaultLocalizer;
import com.autotestfix.backend.localization.TestLocalization;
import com.autotestfix.backend.patching.PatchApplicationService;
import com.autotestfix.backend.patching.PatchApplyResult;
import com.autotestfix.backend.patching.PatchRequest;
import com.autotestfix.backend.patching.RollbackRequest;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Stream;

/**
 * Repairs in a sandbox copy of the repository and verifies the result by re-running the tests.
 * Throws IllegalArgumentException (HTTP 400), VerificationBusyException (HTTP 409),
 * AiServiceException (HTTP 503) or IllegalStateException (HTTP 500).
 */
@Service
public class VerificationService {

    private static final int DEFAULT_ITERATIONS = 3;
    private static final int MAX_ITERATIONS = 5;
    private static final int MAX_FILES = 5_000;
    private static final long MAX_BYTES = 100L * 1024 * 1024;
    private static final Set<String> SKIPPED_DIRS =
            Set.of("target", ".git", ".autotestfix", "node_modules", ".idea", ".gradle");

    public static final String NOTE =
            "Patches were applied and tested in a temporary copy of the repository. "
                    + "The copy is a folder copy, not a Docker container.";

    private final TestFailureAnalysisService analysisService;
    private final FaultLocalizer localizer;
    private final AiServiceClient aiClient;
    private final PatchApplicationService patchService;
    private final ReentrantLock lock = new ReentrantLock();

    public VerificationService(TestFailureAnalysisService analysisService,
                               FaultLocalizer localizer,
                               AiServiceClient aiClient,
                               PatchApplicationService patchService) {
        this.analysisService = analysisService;
        this.localizer = localizer;
        this.aiClient = aiClient;
        this.patchService = patchService;
    }

    public VerificationResult verify(VerificationRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("Request body is missing.");
        }
        Path original = validate(req.repositoryPath());
        int maxIterations = req.maxIterations() == null
                ? DEFAULT_ITERATIONS
                : Math.max(1, Math.min(MAX_ITERATIONS, req.maxIterations()));
        boolean applyToOriginal = Boolean.TRUE.equals(req.applyToOriginal());

        if (!lock.tryLock()) {
            throw new VerificationBusyException(
                    "Another verification is already running. Try again when it finishes.");
        }
        Path sandbox = null;
        try {
            long start = System.currentTimeMillis();
            sandbox = createSandbox(original);
            return run(original, sandbox, maxIterations, applyToOriginal, start);
        } catch (IOException e) {
            throw new IllegalStateException("Could not create the sandbox copy: " + e.getMessage(), e);
        } finally {
            if (sandbox != null) {
                deleteQuietly(sandbox);
            }
            lock.unlock();
        }
    }

    private VerificationResult run(Path original, Path sandbox, int maxIterations,
                                   boolean applyToOriginal, long start) {
        String sandboxPath = sandbox.toString();

        AnalysisReport baseline = analysisService.analyzeRepository(sandboxPath);
        RunSummary before = summarize(baseline);
        String baselineCategory = baseline.analysis().category();

        if ("ALL_PASSED".equals(baselineCategory)) {
            return finish("NO_FAILURES", "All tests already pass, so there is nothing to repair.",
                    original, true, false, List.of(), before, before,
                    List.of(), List.of(), List.of(), start);
        }
        if (!"TEST_FAILURES".equals(baselineCategory)) {
            return finish("BASELINE_NOT_REPAIRABLE",
                    "The starting state is " + baselineCategory
                            + ", not a test failure. Fix that first.",
                    original, true, false, List.of(), before, before,
                    List.of(), List.of(), List.of(), start);
        }

        List<IterationRecord> iterations = new ArrayList<>();
        List<FilePatch> keptPatches = new ArrayList<>();
        AnalysisReport current = baseline;

        for (int i = 1; i <= maxIterations; i++) {
            if (!"TEST_FAILURES".equals(current.analysis().category())) {
                break;
            }
            RunSummary beforeStep = summarize(current);

            FaultLocalizationResult localization = localizer.localize(
                    Path.of(current.repositoryPath()),
                    current.analysis().category(),
                    current.analysis().failedTests());

            // Take the first failed test that gets a proposed patch.
            TestLocalization chosen = null;
            AiRequest chosenRequest = null;
            PatchResponse proposal = null;
            for (TestLocalization test : localization.localizations()) {
                if (test.suspects().isEmpty()) {
                    continue;
                }
                AiRequest request = new AiRequest(test.testClass(), test.testMethod(),
                        test.exceptionType(), test.exceptionMessage(), List.of(), test.suspects());
                PatchResponse response = aiClient.patch(request);
                if ("PROPOSED".equals(response.status())
                        && response.patches() != null && !response.patches().isEmpty()) {
                    chosen = test;
                    chosenRequest = request;
                    proposal = response;
                    break;
                }
            }
            if (chosen == null) {
                iterations.add(new IterationRecord(i, "NO_PATCH",
                        "The AI service could not propose a patch for any failing test.",
                        null, null, null, null, null, 0, 0, null, null, beforeStep, beforeStep));
                break;
            }

            DiagnosisResponse diagnosis = aiClient.diagnose(chosenRequest);
            FilePatch patch = proposal.patches().get(0);

            try {
                patchService.apply(new PatchRequest(sandboxPath, patch.filePath(),
                        patch.startLine(), patch.endLine(),
                        patch.originalCode(), patch.suggestedCode()));
            } catch (RuntimeException e) {
                iterations.add(iteration(i, "APPLY_FAILED", e.getMessage(), chosen, diagnosis,
                        proposal, patch, beforeStep, beforeStep));
                break;
            }

            AnalysisReport after = analysisService.analyzeRepository(sandboxPath);
            RunSummary afterStep = summarize(after);

            if (improved(beforeStep, afterStep)) {
                iterations.add(iteration(i, "KEPT",
                        "Failures and errors went from " + (beforeStep.failures() + beforeStep.errors())
                                + " to " + (afterStep.failures() + afterStep.errors()) + ".",
                        chosen, diagnosis, proposal, patch, beforeStep, afterStep));
                keptPatches.add(patch);
                current = after;
            } else {
                iterations.add(iteration(i, "REJECTED_NO_IMPROVEMENT",
                        "The patch did not reduce failures, so it was discarded.",
                        chosen, diagnosis, proposal, patch, beforeStep, afterStep));
                break;
            }
        }

        RunSummary finalRun = summarize(current);
        boolean verified = !keptPatches.isEmpty()
                && "ALL_PASSED".equals(current.analysis().category())
                && "SUCCESS".equals(current.executionStatus())
                && finalRun.testsRun() > 0
                && finalRun.testsRun() >= before.testsRun();

        List<String> regressions = new ArrayList<>(finalRun.failedTests());
        regressions.removeAll(new HashSet<>(before.failedTests()));

        if (!verified) {
            return finish("UNRESOLVED",
                    "The failures were not fully repaired. Your repository was not changed.",
                    original, true, false, List.of(), before, finalRun,
                    iterations, List.of(), regressions, start);
        }

        // VERIFIED in the sandbox. Optionally apply the same patches to the real repository.
        List<String> backupIds = new ArrayList<>();
        String message = "VERIFIED: the build and all tests pass after the repair, in the sandbox copy. "
                + "Your repository was not changed.";
        boolean applied = false;
        if (applyToOriginal) {
            try {
                for (FilePatch patch : keptPatches) {
                    PatchApplyResult result = patchService.apply(new PatchRequest(original.toString(),
                            patch.filePath(), patch.startLine(), patch.endLine(),
                            patch.originalCode(), patch.suggestedCode()));
                    backupIds.add(result.backupId());
                }
                applied = true;
                message = "VERIFIED: the build and all tests pass after the repair. "
                        + "The patches were applied to your repository (backups: "
                        + backupIds.size() + ").";
            } catch (RuntimeException e) {
                rollbackAll(original, backupIds);
                backupIds = new ArrayList<>();
                message = "VERIFIED in the sandbox, but applying to your repository failed, "
                        + "so it was left unchanged. Reason: " + e.getMessage();
            }
        }

        return finish("VERIFIED", message, original, true, applied, backupIds,
                before, finalRun, iterations, keptPatches, regressions, start);
    }

    // ---------- result helpers ----------

    private VerificationResult finish(String status, String message, Path original,
                                      boolean sandboxUsed, boolean applied, List<String> backupIds,
                                      RunSummary before, RunSummary after,
                                      List<IterationRecord> iterations, List<FilePatch> patches,
                                      List<String> regressions, long start) {
        return new VerificationResult(status, message, original.toString(), sandboxUsed, applied,
                backupIds, before, after, iterations, patches, regressions,
                System.currentTimeMillis() - start, NOTE);
    }

    private IterationRecord iteration(int number, String outcome, String note, TestLocalization test,
                                      DiagnosisResponse diagnosis, PatchResponse proposal,
                                      FilePatch patch, RunSummary before, RunSummary after) {
        return new IterationRecord(number, outcome, note, test.testClass(), test.testMethod(),
                diagnosis.category(), proposal.source(), patch.filePath(), patch.startLine(),
                patch.endLine(), patch.originalCode(), patch.suggestedCode(), before, after);
    }

    private RunSummary summarize(AnalysisReport report) {
        TestAnalysisResult a = report.analysis();
        List<String> names = a.failedTests().stream()
                .map(f -> f.className() + "." + f.methodName())
                .toList();
        return new RunSummary(report.executionStatus(), a.category(), a.testsRun(), a.passed(),
                a.failures(), a.errors(), report.durationMillis(), names);
    }

    /** A patch helps only if the code still builds, tests did not disappear and failures went down. */
    private boolean improved(RunSummary before, RunSummary after) {
        boolean sensible = "TEST_FAILURES".equals(after.category()) || "ALL_PASSED".equals(after.category());
        return sensible
                && after.testsRun() >= before.testsRun()
                && (after.failures() + after.errors()) < (before.failures() + before.errors());
    }

    private void rollbackAll(Path original, List<String> backupIds) {
        for (int i = backupIds.size() - 1; i >= 0; i--) {
            try {
                patchService.rollback(new RollbackRequest(original.toString(), backupIds.get(i)));
            } catch (RuntimeException ignored) {
                // best effort: the backup stays on disk under .autotestfix/backups
            }
        }
    }

    // ---------- validation and sandbox ----------

    private Path validate(String repositoryPath) {
        if (repositoryPath == null || repositoryPath.isBlank()) {
            throw new IllegalArgumentException("repositoryPath must not be empty.");
        }
        Path p;
        try {
            p = Paths.get(repositoryPath.trim()).toAbsolutePath().normalize();
        } catch (InvalidPathException e) {
            throw new IllegalArgumentException("repositoryPath is not a valid path.");
        }
        if (!Files.isDirectory(p)) {
            throw new IllegalArgumentException("Repository folder does not exist: " + p);
        }
        if (!Files.isRegularFile(p.resolve("pom.xml"))) {
            throw new IllegalArgumentException("No pom.xml found. Only Maven projects are supported.");
        }
        return p;
    }

    private Path createSandbox(Path source) throws IOException {
        Path target = Files.createTempDirectory("autotestfix-sandbox-");
        int[] fileCount = {0};
        long[] byteCount = {0};
        try {
            Files.walkFileTree(source, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs)
                        throws IOException {
                    if (!dir.equals(source) && SKIPPED_DIRS.contains(dir.getFileName().toString())) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    Files.createDirectories(target.resolve(source.relativize(dir).toString()));
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs)
                        throws IOException {
                    if (attrs.isSymbolicLink()) {
                        return FileVisitResult.CONTINUE;
                    }
                    fileCount[0]++;
                    byteCount[0] += attrs.size();
                    if (fileCount[0] > MAX_FILES || byteCount[0] > MAX_BYTES) {
                        throw new IOException("The repository is too large to copy into a sandbox "
                                + "(limit " + MAX_FILES + " files or 100 MB).");
                    }
                    Files.copy(file, target.resolve(source.relativize(file).toString()));
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            deleteQuietly(target);
            throw e;
        }
        return target;
    }

    private void deleteQuietly(Path dir) {
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                    // temporary folder: leftovers are harmless
                }
            });
        } catch (IOException ignored) {
            // nothing more to do
        }
    }
}