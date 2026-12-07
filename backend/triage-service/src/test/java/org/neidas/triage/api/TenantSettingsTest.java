package org.neidas.triage.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.neidas.triage.ai.AiClient;
import org.neidas.triage.model.Priority;
import org.neidas.triage.repository.TenantRepository;
import org.neidas.triage.repository.TicketRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.neidas.triage.api.TestLogin.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
        when(aiClient.complete(anyString())).thenAnswer(call -> Optional.of(
                call.getArgument(0, String.class).contains("TICKET or NO_TICKET")
                        ? "TICKET"
                        : "TITLE: Add dark mode\nCATEGORY: feature\nPRIORITY: high\nSUMMARY: User requests a dark mode option."));
        setFeaturePriority(GLOBEX_ADMIN, "MEDIUM").andExpect(status().isOk());

        long acmeComment = submitAndWait(ACME_AGENT);
        long globexComment = submitAndWait(GLOBEX_AGENT);

        assertThat(priorityOfTicketFor(acmeComment)).isEqualTo(Priority.LOW);
        assertThat(priorityOfTicketFor(globexComment)).isEqualTo(Priority.MEDIUM);
    }

    private ResultActions setFeaturePriority(String email, String priority) throws Exception {
        return mockMvc.perform(put("/settings")
                .header(HttpHeaders.AUTHORIZATION, bearer(mockMvc, email))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"featurePriority\": \"" + priority + "\"}"));
    }

    /** Submits the comment and waits until background triage has finished (at most 5 s). */
    private long submitAndWait(String email) throws Exception {
        String token = bearer(mockMvc, email);
        String body = mockMvc.perform(post("/comments").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"" + DARK_MODE + "\"}"))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(body, "$.id")).longValue();

        for (int attempt = 0; attempt < 50; attempt++) {
            String status = JsonPath.read(mockMvc.perform(get("/comments/{id}", id).header(HttpHeaders.AUTHORIZATION, token))
                    .andReturn().getResponse().getContentAsString(), "$.triageStatus");
            if (!"PENDING".equals(status)) {
                assertThat(status).isEqualTo("TICKET_CREATED");
                return id;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Comment " + id + " was not triaged in time");
    }

    private Priority priorityOfTicketFor(long commentId) {
        return ticketRepository.findAll().stream()
                .filter(ticket -> ticket.getCommentId().equals(commentId))
                .findFirst().orElseThrow().getPriority();
    }
}
