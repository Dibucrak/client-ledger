package com.clientledger;

import com.clientledger.domain.BillingType;
import com.clientledger.domain.InvoiceStatus;
import com.clientledger.domain.ProjectStatus;
import com.clientledger.dto.AuthDtos;
import com.clientledger.dto.ClientDtos;
import com.clientledger.dto.InvoiceDtos;
import com.clientledger.dto.ProjectDtos;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClientLedgerWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String registerAndGetToken(String name, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.RegisterRequest(name, email, "SecurePass123!")
                        )))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void endToEndClientProjectInvoiceAndDashboardMetrics() throws Exception {
        String token = registerAndGetToken("Joaquin Freelancer", "joaquin.flow@clientledger.dev");
        String otherToken = registerAndGetToken("Other User", "other.user@clientledger.dev");

        // 1. Create Client
        MvcResult clientRes = mockMvc.perform(post("/api/v1/clients")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ClientDtos.ClientRequest(
                                "Sarah Jenkins",
                                "Northstar Labs",
                                "sarah@northstar.io",
                                "US Eastern timezone client"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Sarah Jenkins"))
                .andReturn();
        UUID clientId = UUID.fromString(
                objectMapper.readTree(clientRes.getResponse().getContentAsString()).get("id").asText()
        );

        // Tenant isolation: another user gets 404 for this client
        mockMvc.perform(get("/api/v1/clients/" + clientId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isNotFound());

        // 2. Create two Projects (1 ACTIVE, 1 PAUSED)
        MvcResult activeProjectRes = mockMvc.perform(post("/api/v1/projects")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProjectDtos.ProjectRequest(
                                clientId,
                                "Payments API Modernization",
                                "Spring Boot 3 + PostgreSQL migration",
                                BillingType.HOURLY,
                                new BigDecimal("65.00"),
                                ProjectStatus.ACTIVE
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();
        UUID activeProjectId = UUID.fromString(
                objectMapper.readTree(activeProjectRes.getResponse().getContentAsString()).get("id").asText()
        );

        mockMvc.perform(post("/api/v1/projects")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProjectDtos.ProjectRequest(
                                clientId,
                                "Legacy Admin Cleanup",
                                "Paused backlog",
                                BillingType.FIXED,
                                new BigDecimal("2500.00"),
                                ProjectStatus.PAUSED
                        ))))
                .andExpect(status().isCreated());

        // Filter projects by status
        mockMvc.perform(get("/api/v1/projects?status=ACTIVE&page=0&size=5")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements").value(1));

        // 3. Create Invoice #1 (will be PAID: 20h * $65 = $1300)
        LocalDate today = LocalDate.now();
        MvcResult paidInvoiceRes = mockMvc.perform(post("/api/v1/invoices")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new InvoiceDtos.InvoiceRequest(
                                activeProjectId,
                                today.minusDays(15),
                                today.plusDays(15),
                                "Sprint 1 delivery",
                                List.of(new InvoiceDtos.InvoiceItemRequest(
                                        "Backend API Development",
                                        new BigDecimal("20"),
                                        new BigDecimal("65.00")
                                ))
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.totalAmount").value(1300.00))
                .andExpect(jsonPath("$.overdue").value(false))
                .andReturn();
        UUID paidInvoiceId = UUID.fromString(
                objectMapper.readTree(paidInvoiceRes.getResponse().getContentAsString()).get("id").asText()
        );

        // Invalid transition DRAFT -> PAID directly must fail with 422
        mockMvc.perform(patch("/api/v1/invoices/" + paidInvoiceId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new InvoiceDtos.InvoiceStatusTransitionRequest(InvoiceStatus.PAID)
                        )))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Invalid State Transition"));

        // Valid transitions: DRAFT -> SENT -> PAID
        mockMvc.perform(patch("/api/v1/invoices/" + paidInvoiceId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new InvoiceDtos.InvoiceStatusTransitionRequest(InvoiceStatus.SENT)
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENT"));

        mockMvc.perform(patch("/api/v1/invoices/" + paidInvoiceId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new InvoiceDtos.InvoiceStatusTransitionRequest(InvoiceStatus.PAID)
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.paidAt").isNotEmpty());

        // 4. Create Invoice #2 (SENT with past dueDate -> automatically OVERDUE: $800)
        MvcResult overdueInvoiceRes = mockMvc.perform(post("/api/v1/invoices")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new InvoiceDtos.InvoiceRequest(
                                activeProjectId,
                                today.minusDays(30),
                                today.minusDays(5),
                                "Overdue milestone",
                                List.of(new InvoiceDtos.InvoiceItemRequest(
                                        "Cloud Infrastructure Setup",
                                        new BigDecimal("1"),
                                        new BigDecimal("800.00")
                                ))
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID overdueInvoiceId = UUID.fromString(
                objectMapper.readTree(overdueInvoiceRes.getResponse().getContentAsString()).get("id").asText()
        );

        mockMvc.perform(patch("/api/v1/invoices/" + overdueInvoiceId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new InvoiceDtos.InvoiceStatusTransitionRequest(InvoiceStatus.SENT)
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overdue").value(true));

        // Filter overdueOnly=true returns only the overdue invoice
        mockMvc.perform(get("/api/v1/invoices?overdueOnly=true")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(overdueInvoiceId.toString()));

        // 5. Verify Dashboard Summary aggregates
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.collectedRevenue").value(1300.00))
                .andExpect(jsonPath("$.pendingAmount").value(800.00))
                .andExpect(jsonPath("$.overdueAmount").value(800.00))
                .andExpect(jsonPath("$.overdueInvoicesCount").value(1))
                .andExpect(jsonPath("$.activeProjectsCount").value(1))
                .andExpect(jsonPath("$.totalClientsCount").value(1))
                .andExpect(jsonPath("$.totalInvoicesCount").value(2))
                .andExpect(jsonPath("$.recentInvoices", hasSize(2)));

        // 6. Referential integrity: cannot delete client with projects (409)
        mockMvc.perform(delete("/api/v1/clients/" + clientId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isConflict());
    }
}
