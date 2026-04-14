package com.crypto.pqc.controller;

import com.crypto.pqc.dto.UpdateResponse;
import com.crypto.pqc.service.ProtocolService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;

/**
 * REST API for the Post-Quantum Secure Update Protocol dashboard.
 */
@RestController
@RequestMapping("/api/update")
public class UpdateController {

    private final ProtocolService protocolService;

    public UpdateController(ProtocolService protocolService) {
        this.protocolService = protocolService;
    }

    private UpdateResponse errorResponse(String message) {
        UpdateResponse error = new UpdateResponse();
        error.success = false;
        error.errorMessage = message;
        error.consoleLogs = Collections.emptyList();
        return error;
    }

    @PostMapping("/deploy")
    public ResponseEntity<UpdateResponse> deploySecureUpdate() {
        try {
            UpdateResponse response = protocolService.deploySecureUpdate();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(errorResponse("Server error: " + e.getMessage()));
        }
    }

    @PostMapping("/rollback-attack")
    public ResponseEntity<UpdateResponse> simulateRollbackAttack() {
        try {
            UpdateResponse response = protocolService.simulateRollbackAttack();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(errorResponse("Server error: " + e.getMessage()));
        }
    }

    @PostMapping("/mitm-attack")
    public ResponseEntity<UpdateResponse> simulateMitMAttack() {
        try {
            UpdateResponse response = protocolService.simulateMitMAttack();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(errorResponse("Server error: " + e.getMessage()));
        }
    }

    @PostMapping("/replay-attack")
    public ResponseEntity<UpdateResponse> simulateReplayAttack() {
        try {
            UpdateResponse response = protocolService.simulateReplayAttack();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(errorResponse("Server error: " + e.getMessage()));
        }
    }
}
