package com.clientledger.controller;

import com.clientledger.domain.ProjectStatus;
import com.clientledger.dto.PageResponse;
import com.clientledger.dto.ProjectDtos;
import com.clientledger.security.CustomUserDetails;
import com.clientledger.service.ProjectService;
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
@RequestMapping("/api/v1/projects")
@Tag(name = "Projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    @Operation(summary = "List projects with optional status and client filters")
    public PageResponse<ProjectDtos.ProjectResponse> list(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) ProjectStatus status,
            @RequestParam(required = false) UUID clientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int clampedSize = Math.min(Math.max(size, 1), 100);
        return projectService.list(
                principal.getId(),
                status,
                clientId,
                PageRequest.of(Math.max(page, 0), clampedSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a project by ID")
    public ProjectDtos.ProjectResponse getById(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id) {
        return projectService.getById(principal.getId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new project for a client")
    public ProjectDtos.ProjectResponse create(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody ProjectDtos.ProjectRequest request) {
        return projectService.create(principal.getId(), request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing project")
    public ProjectDtos.ProjectResponse update(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody ProjectDtos.ProjectRequest request) {
        return projectService.update(principal.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a project without linked invoices")
    public void delete(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID id) {
        projectService.delete(principal.getId(), id);
    }
}
