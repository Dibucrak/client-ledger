package com.clientledger.dto;

import com.clientledger.domain.InvoiceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class InvoiceDtos {

    private InvoiceDtos() {
    }

    public record InvoiceItemRequest(
            @NotBlank(message = "Item description is required")
            @Size(max = 255, message = "Item description must be at most 255 characters")
            String description,

            @NotNull(message = "Quantity is required")
            @DecimalMin(value = "0.01", message = "Quantity must be greater than zero")
            BigDecimal quantity,

            @NotNull(message = "Unit price is required")
            @DecimalMin(value = "0.00", message = "Unit price must be zero or positive")
            BigDecimal unitPrice
    ) {
    }

    public record InvoiceItemResponse(
            UUID id,
            String description,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {
    }

    public record InvoiceRequest(
            @NotNull(message = "Project ID is required")
            UUID projectId,

            @NotNull(message = "Issue date is required")
            LocalDate issueDate,

            @NotNull(message = "Due date is required")
            LocalDate dueDate,

            @Size(max = 2000, message = "Notes must be at most 2000 characters")
            String notes,

            @NotEmpty(message = "At least one invoice line item is required")
            @Valid
            List<InvoiceItemRequest> items
    ) {
    }

    public record InvoiceStatusTransitionRequest(
            @NotNull(message = "Target status is required")
            InvoiceStatus status
    ) {
    }

    public record InvoiceResponse(
            UUID id,
            String invoiceNumber,
            UUID projectId,
            String projectName,
            UUID clientId,
            String clientName,
            LocalDate issueDate,
            LocalDate dueDate,
            InvoiceStatus status,
            boolean overdue,
            BigDecimal totalAmount,
            String notes,
            Instant paidAt,
            List<InvoiceItemResponse> items,
            Instant createdAt,
            Instant updatedAt
    ) {
    }
}
