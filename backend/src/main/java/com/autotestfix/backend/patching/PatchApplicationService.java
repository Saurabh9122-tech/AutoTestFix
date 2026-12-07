package com.autotestfix.backend.patching;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Applies a patch to ONE .java file under src/main/java, with a backup first.
 * Throws IllegalArgumentException for invalid input (HTTP 400),
 * PatchConflictException if the file does not match (HTTP 409),
 * IllegalStateException for disk problems (HTTP 500).
 */
@Service
public class PatchApplicationService {

    private static final int MAX_PATCH_CHARS = 20_000;
    private static final Pattern BACKUP_ID = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    // ---------- apply ----------

    public PatchApplyResult apply(PatchRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("Request body is missing.");
        }
        Path repo = resolveRepository(req.repositoryPath());
        Path file = resolveSourceFile(repo, req.filePath());

        if (req.originalCode() == null || req.originalCode().isBlank()) {
            throw new IllegalArgumentException("originalCode must not be empty.");
        }
        if (req.suggestedCode() == null || req.suggestedCode().isBlank()) {
            throw new IllegalArgumentException("suggestedCode must not be empty.");
        }
        if (req.originalCode().length() > MAX_PATCH_CHARS || req.suggestedCode().length() > MAX_PATCH_CHARS) {
            throw new IllegalArgumentException("The patch is too large (limit " + MAX_PATCH_CHARS + " characters).");
        }
        String expected = stripFinalNewline(normalize(req.originalCode()));
        String replacement = stripFinalNewline(normalize(req.suggestedCode()));
        if (replacement.equals(expected)) {
            throw new IllegalArgumentException("suggestedCode is identical to originalCode.");
        }
        if (!balanced(replacement)) {
            throw new IllegalArgumentException("suggestedCode has unbalanced braces or parentheses.");
        }

        byte[] originalBytes;
        try {
            originalBytes = Files.readAllBytes(file);
            String content = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(originalBytes)).toString();

            String eol = content.contains("\r\n") ? "\r\n" : "\n";
            String normalized = normalize(content);
            List<String> lines = new ArrayList<>(Arrays.asList(normalized.split("\n", -1)));
            int realLineCount = normalized.endsWith("\n") ? lines.size() - 1 : lines.size();

            int start = req.startLine();
            int end = req.endLine();
            if (start < 1 || end < start || end > realLineCount) {
                throw new IllegalArgumentException("Invalid line range " + start + "-" + end
                        + ". The file has " + realLineCount + " lines.");
            }

            String current = String.join("\n", lines.subList(start - 1, end));
            if (!current.equals(expected)) {
                throw new PatchConflictException("Lines " + start + "-" + end + " of "
                        + req.filePath() + " no longer match originalCode. "
                        + "The file was changed after the patch was proposed. Nothing was modified.");
            }

            List<String> updated = new ArrayList<>(lines.subList(0, start - 1));
            updated.addAll(Arrays.asList(replacement.split("\n", -1)));
            updated.addAll(lines.subList(end, lines.size()));
            String newNormalized = String.join("\n", updated);
            String newContent = eol.equals("\r\n") ? newNormalized.replace("\n", "\r\n") : newNormalized;
            byte[] newBytes = newContent.getBytes(StandardCharsets.UTF_8);

            // Backup first, then write.
            String backupId = UUID.randomUUID().toString();
            Path backupDir = backupDir(repo, backupId);
            Files.createDirectories(backupDir);
            Files.write(backupDir.resolve("original.bak"), originalBytes);

            String relative = repo.relativize(file).toString().replace('\\', '/');
            Properties meta = new Properties();
            meta.setProperty("relativePath", relative);
            meta.setProperty("startLine", String.valueOf(start));
            meta.setProperty("endLine", String.valueOf(start + replacement.split("\n", -1).length - 1));
            meta.setProperty("patchedSha256", sha256(newBytes));
            meta.setProperty("createdAt", Instant.now().toString());
            try (OutputStream out = Files.newOutputStream(backupDir.resolve("meta.properties"))) {
                meta.store(out, "AutoTestFix backup");
            }

            try {
                Files.write(file, newBytes);
            } catch (IOException e) {
                try {
                    Files.write(file, originalBytes);
                } catch (IOException ignored) {
                    // best effort: the backup file is still on disk
                }
                throw new IllegalStateException("Could not write the patched file. "
                        + "The original was restored. Details: " + e.getMessage(), e);
            }

            return new PatchApplyResult("APPLIED",
                    "Patch applied. It is NOT verified yet. Re-run the tests to check it.",
                    repo.toString(), relative, start, Integer.parseInt(meta.getProperty("endLine")),
                    backupId, ".autotestfix/backups/" + backupId);

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not read the file (is it valid UTF-8 text?): " + e.getMessage(), e);
        }
    }

    // ---------- rollback ----------

    public PatchApplyResult rollback(RollbackRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("Request body is missing.");
        }
        Path repo = resolveRepository(req.repositoryPath());
        String id = req.backupId() == null ? "" : req.backupId().trim();
        if (!BACKUP_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("backupId is not valid.");
        }
        Path dir = backupDir(repo, id);
        if (!Files.isDirectory(dir)) {
            throw new IllegalArgumentException("No backup with that id exists in this repository.");
        }

        try {
            Properties meta = new Properties();
            try (InputStream in = Files.newInputStream(dir.resolve("meta.properties"))) {
                meta.load(in);
            }
            String relative = meta.getProperty("relativePath");
            String patchedHash = meta.getProperty("patchedSha256");
            if (relative == null || patchedHash == null) {
                throw new IllegalStateException("The backup information is damaged.");
            }

            Path file = resolveSourceFile(repo, relative);
            if (!sha256(Files.readAllBytes(file)).equals(patchedHash)) {
                throw new PatchConflictException("The file has changed since the patch was applied "
                        + "(or was already rolled back), so it was not overwritten.");
            }
            Files.write(file, Files.readAllBytes(dir.resolve("original.bak")));

            return new PatchApplyResult("ROLLED_BACK", "The original file was restored.",
                    repo.toString(), relative,
                    Integer.parseInt(meta.getProperty("startLine", "0")),
                    Integer.parseInt(meta.getProperty("endLine", "0")),
                    id, ".autotestfix/backups/" + id);
        } catch (IOException e) {
            throw new IllegalStateException("Could not roll back: " + e.getMessage(), e);
        }
    }

    // ---------- validation helpers ----------

    private Path resolveRepository(String repositoryPath) {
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
        try {
            return p.toRealPath();
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the repository folder.", e);
        }
    }

    /** Returns the real path of a .java file inside src/main/java, or throws. */
    private Path resolveSourceFile(Path repo, String filePath) {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("filePath must not be empty.");
        }
        Path candidate;
        try {
            candidate = repo.resolve(filePath.trim()).normalize();
        } catch (InvalidPathException e) {
            throw new IllegalArgumentException("filePath is not a valid path.");
        }
        Path srcMain = repo.resolve("src").resolve("main").resolve("java");
        if (!candidate.startsWith(srcMain)) {
            throw new IllegalArgumentException(
                    "Only .java files under src/main/java of the repository can be patched.");
        }
        if (!candidate.getFileName().toString().endsWith(".java")) {
            throw new IllegalArgumentException("Only .java files can be patched.");
        }
        if (!Files.isRegularFile(candidate)) {
            throw new IllegalArgumentException("File not found: " + filePath);
        }
        try {
            Path real = candidate.toRealPath();
            if (!real.startsWith(srcMain.toRealPath())) {
                throw new IllegalArgumentException("The file resolves to a location outside src/main/java.");
            }
            return real;
        } catch (IOException e) {
            throw new IllegalStateException("Could not resolve the file path.", e);
        }
    }

    private Path backupDir(Path repo, String id) {
        return repo.resolve(".autotestfix").resolve("backups").resolve(id);
    }

    // ---------- text helpers ----------

    private String normalize(String text) {
        return text.replace("\r\n", "\n");
    }

    private String stripFinalNewline(String text) {
        return text.endsWith("\n") ? text.substring(0, text.length() - 1) : text;
    }

    private boolean balanced(String code) {
        return count(code, '{') == count(code, '}') && count(code, '(') == count(code, ')');
    }

    private int count(String text, char c) {
        int n = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == c) {
                n++;
            }
        }
        return n;
    }

    private String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available.", e);
        }
    }
}