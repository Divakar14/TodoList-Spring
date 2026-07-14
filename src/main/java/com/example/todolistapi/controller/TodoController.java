package com.example.todolistapi.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.todolistapi.dto.ErrorResponse;
import com.example.todolistapi.dto.TodoCreateRequest;
import com.example.todolistapi.dto.TodoPageResponse;
import com.example.todolistapi.dto.TodoResponse;
import com.example.todolistapi.dto.TodoUpdateRequest;
import com.example.todolistapi.service.TodoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/todos")
@Tag(name = "Todos")
@SecurityRequirement(name = "bearerAuth")
public class TodoController {

    private final TodoService todoService;

    public TodoController(TodoService todoService) {
        this.todoService = todoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create todo", description = "Creates a todo for the authenticated user.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Todo created"),
        @ApiResponse(responseCode = "400", description = "Validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public TodoResponse createTodo(@Valid @RequestBody TodoCreateRequest request) {
        return todoService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update todo", description = "Updates a todo owned by the authenticated user.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Todo updated"),
        @ApiResponse(responseCode = "400", description = "Validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "403", description = "Todo belongs to another user", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "404", description = "Todo not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public TodoResponse updateTodo(@PathVariable Long id, @Valid @RequestBody TodoUpdateRequest request) {
        return todoService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete todo", description = "Deletes a todo owned by the authenticated user.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Todo deleted"),
        @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "403", description = "Todo belongs to another user", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
        @ApiResponse(responseCode = "404", description = "Todo not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public void deleteTodo(@PathVariable Long id) {
        todoService.delete(id);
    }

    @GetMapping
    @Operation(summary = "List todos", description = "Returns the authenticated user's todos with pagination, filtering, and sorting.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Todos returned"),
        @ApiResponse(responseCode = "401", description = "Missing or invalid JWT", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public TodoPageResponse getTodos(
        @Parameter(description = "1-based page number")
        @RequestParam(defaultValue = "1") @Min(1) int page,
        @Parameter(description = "Number of items per page")
        @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit,
        @RequestParam(required = false) Boolean completed,
        @RequestParam(defaultValue = "createdAt") String sortBy,
        @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return todoService.getTodos(page, limit, completed, sortBy, sortDir);
    }
}
