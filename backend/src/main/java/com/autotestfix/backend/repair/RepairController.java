package com.autotestfix.backend.repair;

import com.autotestfix.backend.ai.AiServiceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/repair")
public class RepairController {

    public record SuggestRequest(String repositoryPath) {
    }

    private final RepairSuggestionService service;

    public RepairController(RepairSuggestionService service) {
        this.service = service;
    }

    @PostMapping("/suggest")
    public ResponseEntity<Object> suggest(@RequestBody SuggestRequest request) {
        String path = request == null ? null : request.repositoryPath();
        try {
            return ResponseEntity.ok(service.suggest(path));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (AiServiceException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}