package com.thy.route.controller;

import com.thy.route.dto.request.OfferRequest;
import com.thy.route.dto.response.OfferResponse;
import com.thy.route.service.OfferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/offers")
@RequiredArgsConstructor
@Tag(name = "Offers", description = "Offer/campaign management operations")
public class OfferController {

    private final OfferService offerService;

    @GetMapping
    @Operation(summary = "List all offers")
    public ResponseEntity<List<OfferResponse>> findAll() {
        return ResponseEntity.ok(offerService.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get offer by ID")
    public ResponseEntity<OfferResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(offerService.findById(id));
    }

    @GetMapping("/active")
    @Operation(summary = "List currently active offers (valid date range)")
    public ResponseEntity<List<OfferResponse>> findActiveOffers() {
        return ResponseEntity.ok(offerService.findActiveOffers());
    }

    @PostMapping
    @Operation(summary = "Create a new offer")
    public ResponseEntity<OfferResponse> create(@Valid @RequestBody OfferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(offerService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an offer")
    public ResponseEntity<OfferResponse> update(@PathVariable Long id, @Valid @RequestBody OfferRequest request) {
        return ResponseEntity.ok(offerService.update(id, request));
    }

    @PatchMapping("/{id}/toggle")
    @Operation(summary = "Activate/deactivate an offer")
    public ResponseEntity<OfferResponse> toggleActive(@PathVariable Long id) {
        return ResponseEntity.ok(offerService.toggleActive(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an offer")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        offerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
