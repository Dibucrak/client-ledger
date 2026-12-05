package com.clientledger.service;

import com.clientledger.domain.Client;
import com.clientledger.domain.Project;
import com.clientledger.domain.ProjectStatus;
import com.clientledger.domain.User;
import com.clientledger.dto.PageResponse;
import com.clientledger.dto.ProjectDtos;
import com.clientledger.exception.ConflictException;
import com.clientledger.exception.ResourceNotFoundException;
import com.clientledger.repository.ClientRepository;
import com.clientledger.repository.InvoiceRepository;
import com.clientledger.repository.ProjectRepository;
import com.clientledger.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.UUID;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ClientRepository clientRepository;
    private final InvoiceRepository invoiceRepository;
    private final UserRepository userRepository;

    public ProjectService(ProjectRepository projectRepository,
                          ClientRepository clientRepository,
                          InvoiceRepository invoiceRepository,
                          UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.clientRepository = clientRepository;
        this.invoiceRepository = invoiceRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProjectDtos.ProjectResponse> list(UUID ownerId,
                                                        ProjectStatus status,
                                                        UUID clientId,
                                                        Pageable pageable) {
        Page<Project> page = projectRepository.findFiltered(ownerId, status, clientId, pageable);
        return PageResponse.from(page, this::toResponse);
    }

    @Transactional(readOnly = true)
    public ProjectDtos.ProjectResponse getById(UUID ownerId, UUID projectId) {
        return toResponse(findOwned(ownerId, projectId));
    }

    @Transactional
    public ProjectDtos.ProjectResponse create(UUID ownerId, ProjectDtos.ProjectRequest request) {
        Client client = clientRepository.findByIdAndOwnerId(request.clientId(), ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found: " + request.clientId()));
        User owner = userRepository.getReferenceById(ownerId);

        Project project = new Project(
                owner,
                client,
                request.name().trim(),
                trimOrNull(request.description()),
                request.billingType(),
                request.rate().setScale(2, RoundingMode.HALF_UP),
                request.status()
        );
        return toResponse(projectRepository.save(project));
    }

    @Transactional
    public ProjectDtos.ProjectResponse update(UUID ownerId, UUID projectId, ProjectDtos.ProjectRequest request) {
        Project project = findOwned(ownerId, projectId);
        Client client = clientRepository.findByIdAndOwnerId(request.clientId(), ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found: " + request.clientId()));

        project.setClient(client);
        project.setName(request.name().trim());
        project.setDescription(trimOrNull(request.description()));
        project.setBillingType(request.billingType());
        project.setRate(request.rate().setScale(2, RoundingMode.HALF_UP));
        project.setStatus(request.status());
        return toResponse(projectRepository.save(project));
    }

    @Transactional
    public void delete(UUID ownerId, UUID projectId) {
        Project project = findOwned(ownerId, projectId);
        if (invoiceRepository.existsByProjectIdAndOwnerId(projectId, ownerId)) {
            throw new ConflictException("Cannot delete project with existing invoices");
        }
        projectRepository.delete(project);
    }

    private Project findOwned(UUID ownerId, UUID projectId) {
        return projectRepository.findByIdAndOwnerId(projectId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + projectId));
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private ProjectDtos.ProjectResponse toResponse(Project project) {
        return new ProjectDtos.ProjectResponse(
                project.getId(),
                project.getClient().getId(),
                project.getClient().getName(),
                project.getClient().getCompany(),
                project.getName(),
                project.getDescription(),
                project.getBillingType(),
                project.getRate(),
                project.getStatus(),
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }
}
