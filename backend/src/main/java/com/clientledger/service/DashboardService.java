package com.clientledger.service;

import com.clientledger.domain.InvoiceStatus;
import com.clientledger.domain.ProjectStatus;
import com.clientledger.dto.DashboardSummaryResponse;
import com.clientledger.dto.InvoiceDtos;
import com.clientledger.repository.ClientRepository;
import com.clientledger.repository.InvoiceRepository;
import com.clientledger.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class DashboardService {

    private final InvoiceRepository invoiceRepository;
    private final ProjectRepository projectRepository;
    private final ClientRepository clientRepository;
    private final InvoiceService invoiceService;

    public DashboardService(InvoiceRepository invoiceRepository,
                            ProjectRepository projectRepository,
                            ClientRepository clientRepository,
                            InvoiceService invoiceService) {
        this.invoiceRepository = invoiceRepository;
        this.projectRepository = projectRepository;
        this.clientRepository = clientRepository;
        this.invoiceService = invoiceService;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary(UUID ownerId) {
        LocalDate today = LocalDate.now();
        BigDecimal collectedRevenue = scale(invoiceRepository.sumTotalAmountByOwnerIdAndStatus(ownerId, InvoiceStatus.PAID));
        BigDecimal pendingAmount = scale(invoiceRepository.sumTotalAmountByOwnerIdAndStatus(ownerId, InvoiceStatus.SENT));
        BigDecimal overdueAmount = scale(invoiceRepository.sumOverdueAmount(ownerId, today));
        long overdueCount = invoiceRepository.countOverdue(ownerId, today);
        long activeProjectsCount = projectRepository.countByOwnerIdAndStatus(ownerId, ProjectStatus.ACTIVE);
        long totalClientsCount = clientRepository.countByOwnerId(ownerId);
        long totalInvoicesCount = invoiceRepository.countByOwnerId(ownerId);

        List<InvoiceDtos.InvoiceResponse> recentInvoices = invoiceRepository
                .findTop5ByOwnerIdOrderByCreatedAtDesc(ownerId)
                .stream()
                .map(inv -> invoiceService.toResponse(inv, today))
                .toList();

        return new DashboardSummaryResponse(
                collectedRevenue,
                pendingAmount,
                overdueAmount,
                overdueCount,
                activeProjectsCount,
                totalClientsCount,
                totalInvoicesCount,
                recentInvoices
        );
    }

    private BigDecimal scale(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }
}
