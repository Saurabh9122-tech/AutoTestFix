package com.autotestfix.backend.verification;

import com.autotestfix.backend.ai.AiDtos.AiRequest;
import com.autotestfix.backend.ai.AiDtos.DiagnosisResponse;
import com.autotestfix.backend.ai.AiDtos.FilePatch;
import com.autotestfix.backend.ai.AiDtos.PatchResponse;
import com.autotestfix.backend.ai.AiServiceClient;
import com.autotestfix.backend.analysis.SurefireOutputParser;
import com.autotestfix.backend.analysis.TestFailureAnalysisService;
import com.autotestfix.backend.execution.MavenTestRunner;
import com.autotestfix.backend.execution.TestExecutionService;
import com.autotestfix.backend.localization.FaultLocalizer;
import com.autotestfix.backend.patching.PatchApplicationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VerificationServiceTest {

    static final String REL = "src/main/java/demo/Calculator.java";

    static final String BUGGY = """
            package demo;

            public class Calculator {

                public int add(int a, int b) {
                    return a - b;
                }
            }
            """;

    static final String ORIGINAL_ADD =
            "    public int add(int a, int b) {\n        return a - b;\n    }\n";
    static final String FIXED_ADD =
            "    public int add(int a, int b) {\n        return a + b;\n    }\n";
    static final String STILL_WRONG_ADD =
            "    public int add(int a, int b) {\n        return a * b;\n    }\n";

    static final String FAILING_OUTPUT = """
            [ERROR] demo.CalculatorTest.addsTwoNumbers -- Time elapsed: 0.02 s <<< FAILURE!
            org.opentest4j.AssertionFailedError: expected: <5> but was: <-1>
            \tat demo.CalculatorTest.addsTwoNumbers(CalculatorTest.java:12)

            [ERROR] Tests run: 1, Failures: 1, Errors: 0, Skipped: 0
            [INFO] BUILD FAILURE
            """;

    static final String PASSING_OUTPUT = """
            [INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
            [INFO] BUILD SUCCESS
            """;

    /** Passes only when Calculator.java contains "a + b". */
    static class FakeMaven extends MavenTestRunner {
        FakeMaven() {
            super(5);
        }

        @Override
        public RunOutcome run(Path repoDir) throws IOException {
            String code = Files.readString(repoDir.resolve(REL));
            boolean fixed = code.contains("a + b");
            return new RunOutcome(List.of("mvn", "test"), fixed ? 0 : 1, false,
                    fixed ? PASSING_OUTPUT : FAILING_OUTPUT, false);
        }
    }

    /** suggestedCode == null means "no patch available". */
    static class FakeAi extends AiServiceClient {
        private final String suggestedCode;

        FakeAi(String suggestedCode) {
            super("http://localhost:1");
            this.suggestedCode = suggestedCode;
        }

        @Override
        public DiagnosisResponse diagnose(AiRequest request) {
            return new DiagnosisResponse("rules", "WRONG_OPERATOR", "cause", "why", "fix",
                    "MEDIUM", REL, "add", List.of());
        }

        @Override
        public PatchResponse patch(AiRequest request) {
            if (suggestedCode == null) {
                return new PatchResponse("rules", "NO_PATCH", "LOW", "none",
                        List.of(), List.of(), List.of());
            }
            FilePatch p = new FilePatch(REL, "demo.Calculator", "add", 5, 7,
                    ORIGINAL_ADD, suggestedCode, "because");
            return new PatchResponse("rules", "PROPOSED", "MEDIUM", "because",
                    List.of(p), List.of(REL), List.of());
        }
    }

    static VerificationService service(String suggestedCode) {
        TestFailureAnalysisService analysis = new TestFailureAnalysisService(
                new TestExecutionService(new FakeMaven()), new SurefireOutputParser());
        return new VerificationService(analysis, new FaultLocalizer(),
                new FakeAi(suggestedCode), new PatchApplicationService());
    }

    static Path makeRepo(Path repo, String calculatorSource) throws IOException {
        Files.writeString(repo.resolve("pom.xml"), "<project/>");
        Path calculator = repo.resolve(REL);
        Files.createDirectories(calculator.getParent());
        Files.writeString(calculator, calculatorSource);
        Path test = repo.resolve("src/test/java/demo/CalculatorTest.java");
        Files.createDirectories(test.getParent());
        Files.writeString(test, """
                package demo;

                import org.junit.jupiter.api.Test;
                import static org.junit.jupiter.api.Assertions.assertEquals;

                class CalculatorTest {

                    private final Calculator calculator = new Calculator();

                    @Test
                    void addsTwoNumbers() {
                        assertEquals(5, calculator.add(2, 3));
                    }
                }
                """);
        return calculator;
    }

    @Test
    void verifiedInSandboxWithoutTouchingTheRealRepo(@TempDir Path repo) throws IOException {
        Path calculator = makeRepo(repo, BUGGY);

        VerificationResult result = service(FIXED_ADD)
                .verify(new VerificationRequest(repo.toString(), null, null));

        assertEquals("VERIFIED", result.status());
        assertTrue(result.sandboxUsed());
        assertFalse(result.appliedToOriginal());
        assertEquals(1, result.before().failures());
        assertEquals("ALL_PASSED", result.after().category());
        assertEquals(1, result.iterations().size());
        assertEquals("KEPT", result.iterations().get(0).outcome());
        assertEquals(1, result.verifiedPatches().size());
        assertTrue(result.regressionFailures().isEmpty());
        assertEquals(BUGGY, Files.readString(calculator));
        assertFalse(Files.exists(repo.resolve(".autotestfix")));
    }

    @Test
    void applyToOriginalWritesTheVerifiedFix(@TempDir Path repo) throws IOException {
        Path calculator = makeRepo(repo, BUGGY);

        VerificationResult result = service(FIXED_ADD)
                .verify(new VerificationRequest(repo.toString(), 3, true));

        assertEquals("VERIFIED", result.status());
        assertTrue(result.appliedToOriginal());
        assertEquals(1, result.originalBackupIds().size());
        assertTrue(Files.readString(calculator).contains("return a + b;"));
    }

    @Test
    void unresolvedWhenThePatchDoesNotHelp(@TempDir Path repo) throws IOException {
        Path calculator = makeRepo(repo, BUGGY);

        VerificationResult result = service(STILL_WRONG_ADD)
                .verify(new VerificationRequest(repo.toString(), 3, true));

        assertEquals("UNRESOLVED", result.status());
        assertFalse(result.appliedToOriginal());
        assertEquals("REJECTED_NO_IMPROVEMENT", result.iterations().get(0).outcome());
        assertTrue(result.verifiedPatches().isEmpty());
        assertEquals(BUGGY, Files.readString(calculator));
    }

    @Test
    void unresolvedWhenNoPatchIsAvailable(@TempDir Path repo) throws IOException {
        Path calculator = makeRepo(repo, BUGGY);

        VerificationResult result = service(null)
                .verify(new VerificationRequest(repo.toString(), null, null));

        assertEquals("UNRESOLVED", result.status());
        assertEquals(1, result.iterations().size());
        assertEquals("NO_PATCH", result.iterations().get(0).outcome());
        assertEquals(BUGGY, Files.readString(calculator));
    }

    @Test
    void nothingToRepairWhenTestsAlreadyPass(@TempDir Path repo) throws IOException {
        makeRepo(repo, BUGGY.replace("a - b", "a + b"));

        VerificationResult result = service(FIXED_ADD)
                .verify(new VerificationRequest(repo.toString(), null, null));

        assertEquals("NO_FAILURES", result.status());
        assertTrue(result.iterations().isEmpty());
    }

    @Test
    void invalidPathIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service(FIXED_ADD).verify(new VerificationRequest("", null, null)));
    }

    @Test
    void repositoryWithoutPomIsRejected(@TempDir Path repo) {
        assertThrows(IllegalArgumentException.class,
                () -> service(FIXED_ADD).verify(new VerificationRequest(repo.toString(), null, null)));
    }
}