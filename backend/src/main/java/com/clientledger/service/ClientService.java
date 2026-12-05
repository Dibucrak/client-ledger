package com.clientledger.service;

import com.clientledger.domain.Client;
import com.clientledger.domain.User;
import com.clientledger.dto.ClientDtos;
import com.clientledger.dto.PageResponse;
import com.clientledger.exception.ConflictException;
import com.clientledger.exception.ResourceNotFoundException;
import com.clientledger.repository.ClientRepository;
import com.clientledger.repository.ProjectRepository;
import com.clientledger.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ClientService {

    private final ClientRepository clientRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    public ClientService(ClientRepository clientRepository,
                         ProjectRepository projectRepository,
                         UserRepository userRepository) {
        this.clientRepository = clientRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ClientDtos.ClientResponse> list(UUID ownerId, String search, Pageable pageable) {
        Page<Client> page = (search == null || search.isBlank())
                ? clientRepository.findAllByOwnerId(ownerId, pageable)
                : clientRepository.searchByOwnerId(ownerId, search.trim(), pageable);
        return PageResponse.from(page, this::toResponse);
    }

    @Transactional(readOnly = true)
    public ClientDtos.ClientResponse getById(UUID ownerId, UUID clientId) {
        return toResponse(findOwned(ownerId, clientId));
    }

    @Transactional
    public ClientDtos.ClientResponse create(UUID ownerId, ClientDtos.ClientRequest request) {
        User owner = userRepository.getReferenceById(ownerId);
        Client client = new Client(
                owner,
                request.name().trim(),
                trimOrNull(request.company()),
                request.email().trim().toLowerCase(),
                trimOrNull(request.notes())
        );
        return toResponse(clientRepository.save(client));
    }

    @Transactional
    public ClientDtos.ClientResponse update(UUID ownerId, UUID clientId, ClientDtos.ClientRequest request) {
        Client client = findOwned(ownerId, clientId);
        client.setName(request.name().trim());
        client.setCompany(trimOrNull(request.company()));
        client.setEmail(request.email().trim().toLowerCase());
        client.setNotes(trimOrNull(request.notes()));
        return toResponse(clientRepository.save(client));
    }

    @Transactional
    public void delete(UUID ownerId, UUID clientId) {
        Client client = findOwned(ownerId, clientId);
        if (projectRepository.existsByClientIdAndOwnerId(clientId, ownerId)) {
            throw new ConflictException("Cannot delete client with existing projects");
        }
        clientRepository.delete(client);
    }

    private Client findOwned(UUID ownerId, UUID clientId) {
        return clientRepository.findByIdAndOwnerId(clientId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found: " + clientId));
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private ClientDtos.ClientResponse toResponse(Client client) {
        return new ClientDtos.ClientResponse(
                client.getId(),
                client.getName(),
                client.getCompany(),
                client.getEmail(),
                client.getNotes(),
                client.getCreatedAt(),
                client.getUpdatedAt()
        );
    }
}
