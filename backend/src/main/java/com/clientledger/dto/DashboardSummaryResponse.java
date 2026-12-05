package com.clientledger.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(
        BigDecimal collectedRevenue,
        BigDecimal pendingAmount,
        BigDecimal overdueAmount,
        long overdueInvoicesCount,
        long activeProjectsCount,
        long totalClientsCount,
        long totalInvoicesCount,
        List<InvoiceDtos.InvoiceResponse> recentInvoices
) {
}
