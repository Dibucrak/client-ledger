package com.clientledger.dto;

import com.clientledger.domain.BillingType;
import com.clientledger.domain.ProjectStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class ProjectDtos {

    private ProjectDtos() {
    }

    public record ProjectRequest(
            @NotNull(message = "Client ID is required")
            UUID clientId,

            @NotBlank(message = "Project name is required")
            @Size(max = 160, message = "Project name must be at most 160 characters")
            String name,

            @Size(max = 2000, message = "Description must be at most 2000 characters")
            String description,

            @NotNull(message = "Billing type is required")
            BillingType billingType,

            @NotNull(message = "Rate is required")
            @DecimalMin(value = "0.00", message = "Rate must be zero or positive")
            BigDecimal rate,

            @NotNull(message = "Project status is required")
            ProjectStatus status
    ) {
    }

    public record ProjectResponse(
            UUID id,
            UUID clientId,
            String clientName,
            String clientCompany,
            String name,
            String description,
            BillingType billingType,
            BigDecimal rate,
            ProjectStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {
    }
}
