package com.autotestfix.backend.patching;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PatchControllerTest {

    private final PatchController controller = new PatchController(new PatchApplicationService());

    @Test
    void invalidRequestReturns400() {
        ResponseEntity<Object> response = controller.apply(
                new PatchRequest("", "x", 1, 1, "a", "b"));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void mismatchingOriginalReturns409(@TempDir Path repo) throws IOException {
        PatchApplicationServiceTest.makeRepo(repo);
        ResponseEntity<Object> response = controller.apply(PatchApplicationServiceTest.request(
                repo, "    public int add(int a, int b) {\n        return 1;\n    }\n",
                PatchApplicationServiceTest.FIXED_ADD));
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }

    @Test
    void validPatchReturns200(@TempDir Path repo) throws IOException {
        PatchApplicationServiceTest.makeRepo(repo);
        ResponseEntity<Object> response = controller.apply(PatchApplicationServiceTest.request(
                repo, PatchApplicationServiceTest.ORIGINAL_ADD, PatchApplicationServiceTest.FIXED_ADD));
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }
}