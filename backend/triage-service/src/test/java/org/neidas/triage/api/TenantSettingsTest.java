package org.neidas.triage.api;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.neidas.triage.ai.AiClient;
import org.neidas.triage.model.Priority;
import org.neidas.triage.model.Ticket;
import org.neidas.triage.repository.TenantRepository;
import org.neidas.triage.repository.TicketRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.neidas.triage.api.TestLogin.*;
import static org.neidas.triage.api.TestTriage.modelAlwaysAnswers;
import static org.neidas.triage.api.TestTriage.submitAndGetTicket;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Roles and per-organisation settings: only an ADMIN changes settings, and a change affects only that organisation. */
@ApiTest
class TenantSettingsTest {

    private static final String DARK_MODE = "Love the app, but please add dark mode";

    @Autowired MockMvc mockMvc;
    @Autowired TenantRepository tenantRepository;
    @Autowired TicketRepository ticketRepository;
    @MockitoBean AiClient aiClient;

    @AfterEach
    void restoreDefaults() {
        tenantRepository.findAll().forEach(tenant -> {
            tenant.setFeaturePriority(Priority.LOW);
            tenantRepository.save(tenant);
        });
    }

    @Test
    void agentCannotChangeSettingsButAdminCan() throws Exception {
        setFeaturePriority(GLOBEX_AGENT, "MEDIUM").andExpect(status().isForbidden());

        setFeaturePriority(GLOBEX_ADMIN, "MEDIUM")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantId").value(2))
                .andExpect(jsonPath("$.featurePriority").value("MEDIUM"));

        mockMvc.perform(get("/settings").header(HttpHeaders.AUTHORIZATION, bearer(mockMvc, GLOBEX_AGENT)))
                .andExpect(jsonPath("$.featurePriority").value("MEDIUM"));
        mockMvc.perform(get("/settings").header(HttpHeaders.AUTHORIZATION, bearer(mockMvc, ACME_AGENT)))
                .andExpect(jsonPath("$.featurePriority").value("LOW"));
    }

    @Test
    void sameCommentGetsDifferentPriorityInEachOrganisation() throws Exception {
        // The model always calls the comment a high-priority feature request.
        modelAlwaysAnswers(aiClient,
                "TITLE: Add dark mode\nCATEGORY: feature\nPRIORITY: high\nSUMMARY: User requests a dark mode option.");
        setFeaturePriority(GLOBEX_ADMIN, "MEDIUM").andExpect(status().isOk());

        Ticket acmeTicket = submitAndGetTicket(mockMvc, ticketRepository, ACME_AGENT, DARK_MODE);
        Ticket globexTicket = submitAndGetTicket(mockMvc, ticketRepository, GLOBEX_AGENT, DARK_MODE);

        assertThat(acmeTicket.getPriority()).isEqualTo(Priority.LOW);
        assertThat(globexTicket.getPriority()).isEqualTo(Priority.MEDIUM);
    }

    private ResultActions setFeaturePriority(String email, String priority) throws Exception {
        return mockMvc.perform(put("/settings")
                .header(HttpHeaders.AUTHORIZATION, bearer(mockMvc, email))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"featurePriority\": \"" + priority + "\"}"));
    }
}
