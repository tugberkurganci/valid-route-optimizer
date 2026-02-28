package com.thy.route.controller;

import com.thy.route.dto.request.TransportationRequest;
import com.thy.route.dto.response.TransportationResponse;
import com.thy.route.service.TransportationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transportations")
@RequiredArgsConstructor
@Tag(name = "Transportations", description = "Transportation CRUD operations")
public class TransportationController {

    private final TransportationService transportationService;

    @GetMapping
    @Operation(summary = "List all transportations")
    public ResponseEntity<List<TransportationResponse>> findAll() {
        return ResponseEntity.ok(transportationService.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get transportation by ID")
    public ResponseEntity<TransportationResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(transportationService.findById(id));
    }

    @PostMapping
    @Operation(summary = "Create a new transportation")
    public ResponseEntity<TransportationResponse> create(@Valid @RequestBody TransportationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transportationService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a transportation")
    public ResponseEntity<TransportationResponse> update(@PathVariable Long id,
                                                          @Valid @RequestBody TransportationRequest request) {
        return ResponseEntity.ok(transportationService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a transportation")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        transportationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
