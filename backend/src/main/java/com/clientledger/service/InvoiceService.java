package com.clientledger.service;

import com.clientledger.domain.Invoice;
import com.clientledger.domain.InvoiceItem;
import com.clientledger.domain.InvoiceStatus;
import com.clientledger.domain.Project;
import com.clientledger.domain.User;
import com.clientledger.dto.InvoiceDtos;
import com.clientledger.dto.PageResponse;
import com.clientledger.exception.InvalidStateTransitionException;
import com.clientledger.exception.ResourceNotFoundException;
import com.clientledger.repository.InvoiceRepository;
import com.clientledger.repository.ProjectRepository;
import com.clientledger.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    public InvoiceService(InvoiceRepository invoiceRepository,
                          ProjectRepository projectRepository,
                          UserRepository userRepository) {
        this.invoiceRepository = invoiceRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceDtos.InvoiceResponse> list(UUID ownerId,
                                                        InvoiceStatus status,
                                                        UUID projectId,
                                                        boolean overdueOnly,
                                                        Pageable pageable) {
        LocalDate today = LocalDate.now();
        Page<Invoice> page = invoiceRepository.findFiltered(ownerId, status, projectId, overdueOnly, today, pageable);
        return PageResponse.from(page, inv -> toResponse(inv, today));
    }

    @Transactional(readOnly = true)
    public InvoiceDtos.InvoiceResponse getById(UUID ownerId, UUID invoiceId) {
        return toResponse(findOwned(ownerId, invoiceId), LocalDate.now());
    }

    @Transactional
    public InvoiceDtos.InvoiceResponse create(UUID ownerId, InvoiceDtos.InvoiceRequest request) {
        validateDates(request.issueDate(), request.dueDate());
        Project project = projectRepository.findByIdAndOwnerId(request.projectId(), ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + request.projectId()));
        User owner = userRepository.getReferenceById(ownerId);

        String invoiceNumber = generateInvoiceNumber(ownerId, request.issueDate().getYear());
        Invoice invoice = new Invoice(
                owner,
                project,
                invoiceNumber,
                request.issueDate(),
                request.dueDate(),
                trimOrNull(request.notes())
        );
        invoice.replaceItems(toEntities(request.items()));
        Invoice saved = invoiceRepository.save(invoice);
        return toResponse(saved, LocalDate.now());
    }

    @Transactional
    public InvoiceDtos.InvoiceResponse update(UUID ownerId, UUID invoiceId, InvoiceDtos.InvoiceRequest request) {
        validateDates(request.issueDate(), request.dueDate());
        Invoice invoice = findOwned(ownerId, invoiceId);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new InvalidStateTransitionException("Only DRAFT invoices can be edited");
        }

        Project project = projectRepository.findByIdAndOwnerId(request.projectId(), ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + request.projectId()));

        invoice.setProject(project);
        invoice.setIssueDate(request.issueDate());
        invoice.setDueDate(request.dueDate());
        invoice.setNotes(trimOrNull(request.notes()));
        invoice.replaceItems(toEntities(request.items()));
        Invoice saved = invoiceRepository.save(invoice);
        return toResponse(saved, LocalDate.now());
    }

    @Transactional
    public InvoiceDtos.InvoiceResponse transitionStatus(UUID ownerId, UUID invoiceId, InvoiceStatus targetStatus) {
        Invoice invoice = findOwned(ownerId, invoiceId);
        if (!invoice.getStatus().canTransitionTo(targetStatus)) {
            throw new InvalidStateTransitionException(
                    "Cannot transition invoice from " + invoice.getStatus() + " to " + targetStatus
            );
        }

        invoice.setStatus(targetStatus);
        if (targetStatus == InvoiceStatus.PAID) {
            invoice.setPaidAt(Instant.now());
        }
        Invoice saved = invoiceRepository.save(invoice);
        return toResponse(saved, LocalDate.now());
    }

    @Transactional
    public void delete(UUID ownerId, UUID invoiceId) {
        Invoice invoice = findOwned(ownerId, invoiceId);
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new InvalidStateTransitionException("Only DRAFT invoices can be deleted");
        }
        invoiceRepository.delete(invoice);
    }

    public InvoiceDtos.InvoiceResponse toResponse(Invoice invoice, LocalDate today) {
        List<InvoiceDtos.InvoiceItemResponse> items = invoice.getItems().stream()
                .map(item -> new InvoiceDtos.InvoiceItemResponse(
                        item.getId(),
                        item.getDescription(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getLineTotal()
                ))
                .toList();

        return new InvoiceDtos.InvoiceResponse(
                invoice.getId(),
                invoice.getInvoiceNumber(),
                invoice.getProject().getId(),
                invoice.getProject().getName(),
                invoice.getProject().getClient().getId(),
                invoice.getProject().getClient().getName(),
                invoice.getIssueDate(),
                invoice.getDueDate(),
                invoice.getStatus(),
                invoice.isOverdue(today),
                invoice.getTotalAmount(),
                invoice.getNotes(),
                invoice.getPaidAt(),
                items,
                invoice.getCreatedAt(),
                invoice.getUpdatedAt()
        );
    }

    private Invoice findOwned(UUID ownerId, UUID invoiceId) {
        return invoiceRepository.findByIdAndOwnerId(invoiceId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + invoiceId));
    }

    private void validateDates(LocalDate issueDate, LocalDate dueDate) {
        if (dueDate.isBefore(issueDate)) {
            throw new IllegalArgumentException("Due date cannot be earlier than issue date");
        }
    }

    private List<InvoiceItem> toEntities(List<InvoiceDtos.InvoiceItemRequest> items) {
        return items.stream()
                .map(req -> new InvoiceItem(req.description().trim(), req.quantity(), req.unitPrice()))
                .toList();
    }

    private String generateInvoiceNumber(UUID ownerId, int year) {
        long nextSeq = invoiceRepository.countByOwnerId(ownerId) + 1;
        String suffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return String.format("INV-%d-%04d-%s", year, nextSeq, suffix);
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
