package com.clientledger.controller;

import com.clientledger.dto.DashboardSummaryResponse;
import com.clientledger.security.CustomUserDetails;
import com.clientledger.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    @Operation(summary = "Get aggregated freelance revenue, pending, overdue, and active project metrics")
    public DashboardSummaryResponse summary(@AuthenticationPrincipal CustomUserDetails principal) {
        return dashboardService.getSummary(principal.getId());
    }
}
