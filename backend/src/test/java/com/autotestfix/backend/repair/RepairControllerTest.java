package com.autotestfix.backend.repair;

import com.autotestfix.backend.ai.AiDtos.AiRequest;
import com.autotestfix.backend.ai.AiDtos.DiagnosisResponse;
import com.autotestfix.backend.ai.AiServiceClient;
import com.autotestfix.backend.ai.AiServiceException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RepairControllerTest {

    /** A client that behaves as if the Python service is switched off. */
    private static AiServiceClient downClient() {
        return new AiServiceClient("http://localhost:1") {
            @Override
            public DiagnosisResponse diagnose(AiRequest request) {
                throw new AiServiceException("AI service is down", null);
            }
        };
    }

    @Test
    void invalidPathReturns400() {
        var controller = new RepairController(RepairSuggestionServiceTest.buildService(downClient()));

        ResponseEntity<Object> response = controller.suggest(new RepairController.SuggestRequest(""));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void aiServiceDownReturns503(@TempDir Path repo) throws IOException {
        RepairSuggestionServiceTest.makeRepo(repo);
        var controller = new RepairController(RepairSuggestionServiceTest.buildService(downClient()));

        ResponseEntity<Object> response =
                controller.suggest(new RepairController.SuggestRequest(repo.toString()));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
    }
}