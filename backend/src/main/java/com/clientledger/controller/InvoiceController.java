package com.clientledger.controller;

import com.clientledger.domain.InvoiceStatus;
import com.clientledger.dto.InvoiceDtos;
import com.clientledger.dto.PageResponse;
import com.clientledger.security.CustomUserDetails;
import com.clientledger.service.InvoiceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/invoices")
@Tag(name = "Invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping
    @Operation(summary = "List invoices with status, project, and overdue filters")
    public PageResponse<InvoiceDtos.InvoiceResponse> list(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) UUID projectId,
            @RequestParam(defaultValue = "false") boolean overdueOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int clampedSize = Math.min(Math.max(size, 1), 100);
        return invoiceService.list(
                principal.getId(),
                status,
                projectId,
                overdueOnly,
                PageRequest.of(Math.max(page, 0), clampedSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an invoice with line items by ID")
    public InvoiceDtos.InvoiceResponse getById(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id) {
        return invoiceService.getById(principal.getId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new DRAFT invoice with line items")
    public InvoiceDtos.InvoiceResponse create(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody InvoiceDtos.InvoiceRequest request) {
        return invoiceService.create(principal.getId(), request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing DRAFT invoice")
    public InvoiceDtos.InvoiceResponse update(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody InvoiceDtos.InvoiceRequest request) {
        return invoiceService.update(principal.getId(), id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Advance invoice status (DRAFT -> SENT -> PAID)")
    public InvoiceDtos.InvoiceResponse transitionStatus(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody InvoiceDtos.InvoiceStatusTransitionRequest request) {
        return invoiceService.transitionStatus(principal.getId(), id, request.status());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a DRAFT invoice")
    public void delete(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id) {
        invoiceService.delete(principal.getId(), id);
    }
}
