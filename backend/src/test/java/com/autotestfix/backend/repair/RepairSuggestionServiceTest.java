package com.autotestfix.backend.repair;

import com.autotestfix.backend.ai.AiDtos.AiRequest;
import com.autotestfix.backend.ai.AiDtos.DiagnosisResponse;
import com.autotestfix.backend.ai.AiDtos.FilePatch;
import com.autotestfix.backend.ai.AiDtos.PatchResponse;
import com.autotestfix.backend.ai.AiServiceClient;
import com.autotestfix.backend.analysis.SurefireOutputParser;
import com.autotestfix.backend.analysis.TestFailureAnalysisService;
import com.autotestfix.backend.execution.MavenTestRunner;
import com.autotestfix.backend.execution.TestExecutionService;
import com.autotestfix.backend.localization.FaultLocalizationService;
import com.autotestfix.backend.localization.FaultLocalizer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepairSuggestionServiceTest {

    static final String FAILING_OUTPUT = """
            [ERROR] demo.CalculatorTest.addsTwoNumbers -- Time elapsed: 0.02 s <<< FAILURE!
            org.opentest4j.AssertionFailedError: expected: <5> but was: <-1>
            \tat demo.CalculatorTest.addsTwoNumbers(CalculatorTest.java:12)

            [ERROR] Tests run: 1, Failures: 1, Errors: 0, Skipped: 0
            [INFO] BUILD FAILURE
            """;

    /** Builds the real Module 1-3 chain, with Maven replaced by a fake runner. */
    static RepairSuggestionService buildService(AiServiceClient client) {
        MavenTestRunner fakeMaven = new MavenTestRunner(5) {
            @Override
            public RunOutcome run(Path repoDir) {
                return new RunOutcome(List.of("mvn", "test"), 1, false, FAILING_OUTPUT, false);
            }
        };
        TestFailureAnalysisService analysis = new TestFailureAnalysisService(
                new TestExecutionService(fakeMaven), new SurefireOutputParser());
        return new RepairSuggestionService(
                new FaultLocalizationService(analysis, new FaultLocalizer()), client);
    }

    static void makeRepo(Path repo) throws IOException {
        Files.writeString(repo.resolve("pom.xml"), "<project/>");
        Files.createDirectories(repo.resolve("src/main/java/demo"));
        Files.createDirectories(repo.resolve("src/test/java/demo"));
        Files.writeString(repo.resolve("src/main/java/demo/Calculator.java"), """
                package demo;

                public class Calculator {

                    public int add(int a, int b) {
                        return a - b;
                    }
                }
                """);
        Files.writeString(repo.resolve("src/test/java/demo/CalculatorTest.java"), """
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
    }

    @Test
    void suggestionCombinesLocalizationAndAiAnswers(@TempDir Path repo) throws IOException {
        makeRepo(repo);
        AtomicReference<AiRequest> sent = new AtomicReference<>();

        AiServiceClient fakeClient = new AiServiceClient("http://localhost:1") {
            @Override
            public DiagnosisResponse diagnose(AiRequest request) {
                sent.set(request);
                return new DiagnosisResponse("rules", "WRONG_OPERATOR", "cause", "why",
                        "fix", "MEDIUM", "src/main/java/demo/Calculator.java", "add", List.of());
            }

            @Override
            public PatchResponse patch(AiRequest request) {
                FilePatch p = new FilePatch("src/main/java/demo/Calculator.java", "demo.Calculator",
                        "add", 5, 7, "old", "new", "because");
                return new PatchResponse("rules", "PROPOSED", "MEDIUM", "because",
                        List.of(p), List.of(p.filePath()), List.of());
            }
        };

        var result = buildService(fakeClient).suggest(repo.toString());

        assertEquals("TEST_FAILURES", result.analysisCategory());
        assertEquals(1, result.suggestions().size());
        assertEquals("WRONG_OPERATOR", result.suggestions().get(0).diagnosis().category());
        assertEquals("PROPOSED", result.suggestions().get(0).patch().status());
        assertTrue(result.note().contains("proposals only"));

        // The AI service received the failing test and the suspect method's code.
        assertEquals("addsTwoNumbers", sent.get().testMethod());
        assertEquals(1, sent.get().suspects().size());
        assertEquals("add", sent.get().suspects().get(0).methodName());
        assertTrue(sent.get().suspects().get(0).sourceSnippet().contains("return a - b;"));
    }
}