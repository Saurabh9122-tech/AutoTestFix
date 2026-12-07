package com.autotestfix.backend.verification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class VerificationControllerTest {

    @Test
    void invalidPathReturns400() {
        var controller = new VerificationController(VerificationServiceTest.service("x"));

        ResponseEntity<Object> response =
                controller.repair(new VerificationRequest("", null, null));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void verifiedRepairReturns200(@TempDir Path repo) throws IOException {
        VerificationServiceTest.makeRepo(repo, VerificationServiceTest.BUGGY);
        var controller = new VerificationController(
                VerificationServiceTest.service(VerificationServiceTest.FIXED_ADD));

        ResponseEntity<Object> response =
                controller.repair(new VerificationRequest(repo.toString(), null, null));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        var result = assertInstanceOf(VerificationResult.class, response.getBody());
        assertEquals("VERIFIED", result.status());
    }
}