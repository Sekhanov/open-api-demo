package com.example.demo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Standard error response")
public record ErrorResponse(

        @Schema(description = "HTTP status code", example = "404")
        int status,

        @Schema(description = "Error message", example = "Item not found")
        String message,

        @Schema(description = "Timestamp of the error", example = "2026-03-31T12:00:00Z")
        String timestamp
) {
}

