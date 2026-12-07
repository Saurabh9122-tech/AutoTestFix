package com.autotestfix.backend.patching;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PatchApplicationServiceTest {

    static final String SOURCE = """
            package demo;

            public class Calculator {

                public int add(int a, int b) {
                    return a - b;
                }

                public int subtract(int a, int b) {
                    return a - b;
                }
            }
            """;

    static final String ORIGINAL_ADD =
            "    public int add(int a, int b) {\n        return a - b;\n    }\n";
    static final String FIXED_ADD =
            "    public int add(int a, int b) {\n        return a + b;\n    }\n";
    static final String REL = "src/main/java/demo/Calculator.java";

    private final PatchApplicationService service = new PatchApplicationService();

    /** Creates a tiny Maven repo and returns the path of Calculator.java. */
    static Path makeRepo(Path repo) throws IOException {
        Files.writeString(repo.resolve("pom.xml"), "<project/>");
        Path file = repo.resolve(REL);
        Files.createDirectories(file.getParent());
        Files.writeString(file, SOURCE);
        return file;
    }

    static PatchRequest request(Path repo, String original, String suggested) {
        return new PatchRequest(repo.toString(), REL, 5, 7, original, suggested);
    }

    @Test
    void appliesPatchToTheTargetLinesOnly(@TempDir Path repo) throws IOException {
        Path file = makeRepo(repo);

        PatchApplyResult result = service.apply(request(repo, ORIGINAL_ADD, FIXED_ADD));

        assertEquals("APPLIED", result.status());
        assertEquals(SOURCE.replace(ORIGINAL_ADD, FIXED_ADD), Files.readString(file));
        Path backup = repo.resolve(".autotestfix/backups").resolve(result.backupId()).resolve("original.bak");
        assertEquals(SOURCE, Files.readString(backup));
    }

    @Test
    void keepsWindowsLineEndings(@TempDir Path repo) throws IOException {
        Path file = makeRepo(repo);
        Files.writeString(file, SOURCE.replace("\n", "\r\n"));

        service.apply(request(repo, ORIGINAL_ADD, FIXED_ADD));

        assertEquals(SOURCE.replace(ORIGINAL_ADD, FIXED_ADD).replace("\n", "\r\n"),
                Files.readString(file));
    }

    @Test
    void refusesWhenFileNoLongerMatches(@TempDir Path repo) throws IOException {
        Path file = makeRepo(repo);
        String changed = SOURCE.replaceFirst("return a - b;", "return 0;");
        Files.writeString(file, changed);

        assertThrows(PatchConflictException.class,
                () -> service.apply(request(repo, ORIGINAL_ADD, FIXED_ADD)));

        assertEquals(changed, Files.readString(file));
        assertFalse(Files.exists(repo.resolve(".autotestfix")));
    }

    @Test
    void refusesPathTraversal(@TempDir Path repo) throws IOException {
        makeRepo(repo);
        PatchRequest bad = new PatchRequest(repo.toString(), "../outside/Evil.java", 1, 1, "a", "b");
        assertThrows(IllegalArgumentException.class, () -> service.apply(bad));
    }

    @Test
    void refusesTestFiles(@TempDir Path repo) throws IOException {
        makeRepo(repo);
        Path test = repo.resolve("src/test/java/demo/CalculatorTest.java");
        Files.createDirectories(test.getParent());
        Files.writeString(test, "class CalculatorTest {\n}\n");

        PatchRequest bad = new PatchRequest(repo.toString(),
                "src/test/java/demo/CalculatorTest.java", 1, 1, "class CalculatorTest {", "class X {");
        assertThrows(IllegalArgumentException.class, () -> service.apply(bad));
    }

    @Test
    void refusesNonJavaFiles(@TempDir Path repo) throws IOException {
        makeRepo(repo);
        PatchRequest bad = new PatchRequest(repo.toString(), "pom.xml", 1, 1, "<project/>", "<x/>");
        assertThrows(IllegalArgumentException.class, () -> service.apply(bad));
    }

    @Test
    void refusesInvalidLineRange(@TempDir Path repo) throws IOException {
        makeRepo(repo);
        assertThrows(IllegalArgumentException.class, () -> service.apply(
                new PatchRequest(repo.toString(), REL, 5, 99, ORIGINAL_ADD, FIXED_ADD)));
        assertThrows(IllegalArgumentException.class, () -> service.apply(
                new PatchRequest(repo.toString(), REL, 0, 7, ORIGINAL_ADD, FIXED_ADD)));
        assertThrows(IllegalArgumentException.class, () -> service.apply(
                new PatchRequest(repo.toString(), REL, 7, 5, ORIGINAL_ADD, FIXED_ADD)));
    }

    @Test
    void refusesUnchangedPatch(@TempDir Path repo) throws IOException {
        makeRepo(repo);
        assertThrows(IllegalArgumentException.class,
                () -> service.apply(request(repo, ORIGINAL_ADD, ORIGINAL_ADD)));
    }

    @Test
    void refusesUnbalancedPatch(@TempDir Path repo) throws IOException {
        makeRepo(repo);
        String broken = "    public int add(int a, int b) {\n        return a + b;\n";
        assertThrows(IllegalArgumentException.class,
                () -> service.apply(request(repo, ORIGINAL_ADD, broken)));
    }

    @Test
    void refusesNonMavenRepository(@TempDir Path repo) {
        assertThrows(IllegalArgumentException.class,
                () -> service.apply(request(repo, ORIGINAL_ADD, FIXED_ADD)));
    }

    @Test
    void rollbackRestoresTheOriginalFile(@TempDir Path repo) throws IOException {
        Path file = makeRepo(repo);
        PatchApplyResult applied = service.apply(request(repo, ORIGINAL_ADD, FIXED_ADD));

        PatchApplyResult rolledBack = service.rollback(
                new RollbackRequest(repo.toString(), applied.backupId()));

        assertEquals("ROLLED_BACK", rolledBack.status());
        assertEquals(SOURCE, Files.readString(file));
    }

    @Test
    void rollbackRefusesWhenFileWasEditedAfterwards(@TempDir Path repo) throws IOException {
        Path file = makeRepo(repo);
        PatchApplyResult applied = service.apply(request(repo, ORIGINAL_ADD, FIXED_ADD));
        String edited = Files.readString(file) + "// my own edit\n";
        Files.writeString(file, edited);

        assertThrows(PatchConflictException.class, () -> service.rollback(
                new RollbackRequest(repo.toString(), applied.backupId())));

        assertEquals(edited, Files.readString(file));
    }

    @Test
    void rollbackRejectsInvalidBackupId(@TempDir Path repo) throws IOException {
        makeRepo(repo);
        assertThrows(IllegalArgumentException.class, () -> service.rollback(
                new RollbackRequest(repo.toString(), "../../etc")));
        assertTrue(Files.exists(repo.resolve(REL)));
    }
}