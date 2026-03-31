package com.example.demo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Represents an item in the system")
public record ItemDto(

        @Schema(description = "Unique identifier", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
        Long id,

        @Schema(description = "Item name", example = "Widget", requiredMode = Schema.RequiredMode.REQUIRED, minLength = 1, maxLength = 100)
        String name,

        @Schema(description = "Item description", example = "A useful widget", nullable = true)
        String description,

        @Schema(description = "Price in USD", example = "19.99", minimum = "0")
        Double price,

        @Schema(description = "Item category", example = "ELECTRONICS", allowableValues = {"ELECTRONICS", "CLOTHING", "FOOD", "OTHER"})
        String category,

        @Schema(description = "Whether the item is active", example = "true", defaultValue = "true")
        Boolean active
) {
}

