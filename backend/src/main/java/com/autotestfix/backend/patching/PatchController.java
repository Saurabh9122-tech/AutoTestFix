package com.autotestfix.backend.patching;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.function.Supplier;

@RestController
@RequestMapping("/api/patch")
public class PatchController {

    private final PatchApplicationService service;

    public PatchController(PatchApplicationService service) {
        this.service = service;
    }

    @PostMapping("/apply")
    public ResponseEntity<Object> apply(@RequestBody PatchRequest request) {
        return handle(() -> service.apply(request));
    }

    @PostMapping("/rollback")
    public ResponseEntity<Object> rollback(@RequestBody RollbackRequest request) {
        return handle(() -> service.rollback(request));
    }

    private ResponseEntity<Object> handle(Supplier<PatchApplyResult> action) {
        try {
            return ResponseEntity.ok(action.get());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (PatchConflictException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }
}