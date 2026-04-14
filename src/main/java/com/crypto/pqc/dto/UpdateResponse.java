package com.crypto.pqc.dto;

import java.util.List;

/**
 * API response for update deployment and rollback simulation.
 */
public class UpdateResponse {
    public boolean success;
    public String version;
    public String errorMessage;
    public List<StepResultDto> steps;
    /** Verbose cryptographic step logs for live console display. */
    public List<String> consoleLogs;

    public static class StepResultDto {
        public String name;
        public String status;  // "pending", "success", "failed"
        public String message;

        public StepResultDto() {}

        public StepResultDto(String name, String status, String message) {
            this.name = name;
            this.status = status;
            this.message = message;
        }
    }
}
