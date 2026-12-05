package com.clientledger.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class ClientDtos {

    private ClientDtos() {
    }

    public record ClientRequest(
            @NotBlank(message = "Client name is required")
            @Size(max = 120, message = "Client name must be at most 120 characters")
            String name,

            @Size(max = 140, message = "Company name must be at most 140 characters")
            String company,

            @NotBlank(message = "Client email is required")
            @Email(message = "Client email must be valid")
            @Size(max = 160, message = "Client email must be at most 160 characters")
            String email,

            @Size(max = 2000, message = "Notes must be at most 2000 characters")
            String notes
    ) {
    }

    public record ClientResponse(
            UUID id,
            String name,
            String company,
            String email,
            String notes,
            Instant createdAt,
            Instant updatedAt
    ) {
    }
}
