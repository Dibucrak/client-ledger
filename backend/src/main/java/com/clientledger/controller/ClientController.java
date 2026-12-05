package com.clientledger.controller;

import com.clientledger.dto.ClientDtos;
import com.clientledger.dto.PageResponse;
import com.clientledger.security.CustomUserDetails;
import com.clientledger.service.ClientService;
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
@RequestMapping("/api/v1/clients")
@Tag(name = "Clients")
public class ClientController {

    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @GetMapping
    @Operation(summary = "List clients with pagination and search")
    public PageResponse<ClientDtos.ClientResponse> list(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int clampedSize = Math.min(Math.max(size, 1), 100);
        return clientService.list(
                principal.getId(),
                search,
                PageRequest.of(Math.max(page, 0), clampedSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a client by ID")
    public ClientDtos.ClientResponse getById(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id) {
        return clientService.getById(principal.getId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new client")
    public ClientDtos.ClientResponse create(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody ClientDtos.ClientRequest request) {
        return clientService.create(principal.getId(), request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing client")
    public ClientDtos.ClientResponse update(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody ClientDtos.ClientRequest request) {
        return clientService.update(principal.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a client without linked projects")
    public void delete(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id) {
        clientService.delete(principal.getId(), id);
    }
}
