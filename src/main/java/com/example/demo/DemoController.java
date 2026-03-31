package com.example.demo;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/api/items")
@Tag(name = "Items", description = "CRUD operations for items")
public class DemoController {

    private final List<ItemDto> items = new CopyOnWriteArrayList<>();
    private final AtomicLong idCounter = new AtomicLong(1);

    // ── GET all ────────────────────────────────────────────────────────────────

    @GetMapping
    @Operation(
            summary = "List all items",
            description = "Returns a paginated list of items, optionally filtered by category.",
            operationId = "listItems"
    )
    @Parameters({
            @Parameter(name = "category", description = "Filter by category",
                    in = ParameterIn.QUERY, required = false,
                    schema = @Schema(type = "string", allowableValues = {"ELECTRONICS", "CLOTHING", "FOOD", "OTHER"})),
            @Parameter(name = "page", description = "Page number (0-based)",
                    in = ParameterIn.QUERY, schema = @Schema(type = "integer", defaultValue = "0", minimum = "0")),
            @Parameter(name = "size", description = "Page size",
                    in = ParameterIn.QUERY, schema = @Schema(type = "integer", defaultValue = "10", minimum = "1", maximum = "100"))
    })
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved items",
                    headers = @Header(name = "X-Total-Count", description = "Total number of items",
                            schema = @Schema(type = "integer")),
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = ItemDto.class))))
    })
    public ResponseEntity<List<ItemDto>> listItems(
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        List<ItemDto> result = items.stream()
                .filter(i -> category == null || category.equals(i.category()))
                .skip((long) page * size)
                .limit(size)
                .toList();

        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(items.size()))
                .body(result);
    }

    // ── GET by id ──────────────────────────────────────────────────────────────

    @GetMapping("/{id}")
    @Operation(
            summary = "Get item by ID",
            description = "Retrieves a single item by its unique identifier.",
            operationId = "getItemById"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Item found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ItemDto.class),
                            examples = @ExampleObject(name = "sample",
                                    summary = "Example item",
                                    value = """
                                            { "id": 1, "name": "Widget", "description": "A useful widget", "price": 19.99, "category": "ELECTRONICS", "active": true }
                                            """))),
            @ApiResponse(responseCode = "404", description = "Item not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> getItemById(
            @Parameter(description = "Item ID", required = true, example = "1")
            @PathVariable Long id) {

        return items.stream()
                .filter(i -> id.equals(i.id()))
                .findFirst()
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ErrorResponse(404, "Item not found", Instant.now().toString())));
    }

    // ── POST ───────────────────────────────────────────────────────────────────

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Create a new item",
            description = "Creates a new item and returns it with the generated ID.",
            operationId = "createItem",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Item to create",
            required = true,
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = ItemDto.class),
                    examples = {
                            @ExampleObject(name = "electronics",
                                    summary = "Electronics example",
                                    value = """
                                            { "name": "Laptop", "description": "High-end laptop", "price": 1299.99, "category": "ELECTRONICS", "active": true }
                                            """),
                            @ExampleObject(name = "food",
                                    summary = "Food example",
                                    value = """
                                            { "name": "Organic Coffee", "description": "Fair trade coffee", "price": 14.50, "category": "FOOD", "active": true }
                                            """)
                    }
            )
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Item created",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ItemDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ItemDto> createItem(@RequestBody ItemDto item) {
        ItemDto created = new ItemDto(
                idCounter.getAndIncrement(),
                item.name(), item.description(), item.price(), item.category(), item.active());
        items.add(created);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // ── PUT ────────────────────────────────────────────────────────────────────

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Update an item",
            description = "Replaces an existing item entirely.",
            operationId = "updateItem",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Item updated",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ItemDto.class))),
            @ApiResponse(responseCode = "404", description = "Item not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> updateItem(
            @Parameter(description = "Item ID", required = true, example = "1")
            @PathVariable Long id,
            @RequestBody ItemDto item) {

        for (int i = 0; i < items.size(); i++) {
            if (id.equals(items.get(i).id())) {
                ItemDto updated = new ItemDto(id, item.name(), item.description(), item.price(), item.category(), item.active());
                items.set(i, updated);
                return ResponseEntity.ok(updated);
            }
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(404, "Item not found", Instant.now().toString()));
    }

    // ── DELETE ─────────────────────────────────────────────────────────────────

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Delete an item",
            description = "Deletes an item by ID. Requires API key.",
            operationId = "deleteItem",
            security = @SecurityRequirement(name = "apiKey")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Item deleted"),
            @ApiResponse(responseCode = "404", description = "Item not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> deleteItem(
            @Parameter(description = "Item ID", required = true, example = "1")
            @PathVariable Long id) {

        boolean removed = items.removeIf(i -> id.equals(i.id()));
        if (removed) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(404, "Item not found", Instant.now().toString()));
    }

    // ── PATCH (partial update) ─────────────────────────────────────────────────

    @PatchMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Partially update an item",
            description = "Updates only the provided fields of an item.",
            operationId = "patchItem",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Fields to update",
            required = true,
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    examples = @ExampleObject(name = "pricePatch",
                            summary = "Update price only",
                            value = """
                                    { "price": 24.99 }
                                    """)
            )
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Item updated",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ItemDto.class))),
            @ApiResponse(responseCode = "404", description = "Item not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<?> patchItem(
            @Parameter(description = "Item ID", required = true, example = "1")
            @PathVariable Long id,
            @RequestBody Map<String, Object> fields) {

        for (int i = 0; i < items.size(); i++) {
            ItemDto existing = items.get(i);
            if (id.equals(existing.id())) {
                ItemDto patched = new ItemDto(
                        id,
                        fields.containsKey("name") ? (String) fields.get("name") : existing.name(),
                        fields.containsKey("description") ? (String) fields.get("description") : existing.description(),
                        fields.containsKey("price") ? ((Number) fields.get("price")).doubleValue() : existing.price(),
                        fields.containsKey("category") ? (String) fields.get("category") : existing.category(),
                        fields.containsKey("active") ? (Boolean) fields.get("active") : existing.active()
                );
                items.set(i, patched);
                return ResponseEntity.ok(patched);
            }
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(404, "Item not found", Instant.now().toString()));
    }

    // ── Search with header param ───────────────────────────────────────────────

    @GetMapping("/search")
    @Operation(
            summary = "Search items",
            description = "Full-text search across item names and descriptions. Demonstrates header and cookie parameters.",
            operationId = "searchItems",
            deprecated = true   // ← shows the endpoint as deprecated in Swagger UI
    )
    @Parameters({
            @Parameter(name = "q", description = "Search query", in = ParameterIn.QUERY, required = true,
                    schema = @Schema(type = "string", minLength = 1)),
            @Parameter(name = "X-Correlation-Id", description = "Correlation ID for tracing",
                    in = ParameterIn.HEADER, required = false,
                    schema = @Schema(type = "string", format = "uuid"))
    })
    @ApiResponse(responseCode = "200", description = "Search results",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                    array = @ArraySchema(schema = @Schema(implementation = ItemDto.class))))
    public List<ItemDto> searchItems(
            @RequestParam String q,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {

        String lower = q.toLowerCase();
        return items.stream()
                .filter(i -> (i.name() != null && i.name().toLowerCase().contains(lower))
                        || (i.description() != null && i.description().toLowerCase().contains(lower)))
                .toList();
    }

    // ── Hidden endpoint ────────────────────────────────────────────────────────

    @GetMapping("/internal/health")
    @Operation(
            summary = "Health check",
            description = "Internal health check endpoint – hidden from public docs.",
            hidden = true   // ← hidden in Swagger UI
    )
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
