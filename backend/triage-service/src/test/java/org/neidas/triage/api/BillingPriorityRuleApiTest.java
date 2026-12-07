package org.neidas.triage.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.neidas.triage.ai.AiClient;
import org.neidas.triage.model.Priority;
import org.neidas.triage.model.Ticket;
import org.neidas.triage.repository.TicketRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.neidas.triage.api.TestLogin.ACME_AGENT;
import static org.neidas.triage.api.TestLogin.bearer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Rule 7 through the whole application: the new rule class is picked up by the main module
 * without any change to TriageService or the existing rules.
 */
@ApiTest
class BillingPriorityRuleApiTest {

    @Autowired MockMvc mockMvc;
    @Autowired TicketRepository ticketRepository;
    @MockitoBean AiClient aiClient;

    @Test
    void billingTicketSuggestedAsLowIsSavedAsMedium() throws Exception {
        givenModelAnswers("TITLE: Invoice wrong\nCATEGORY: billing\nPRIORITY: low\nSUMMARY: The invoice shows the wrong company name.");

        Ticket ticket = submitAndGetTicket("My invoice shows the wrong company name.");

        assertThat(ticket.getPriority()).isEqualTo(Priority.MEDIUM);
    }

    @Test
    void featureTicketStillFollowsTheOrganisationSetting() throws Exception {
        givenModelAnswers("TITLE: Add dark mode\nCATEGORY: feature\nPRIORITY: high\nSUMMARY: User requests a dark mode option.");

        Ticket ticket = submitAndGetTicket("Love the app, but please add dark mode");

        assertThat(ticket.getPriority()).isEqualTo(Priority.LOW);
    }

    private void givenModelAnswers(String ticketAnswer) {
        when(aiClient.complete(anyString())).thenAnswer(call -> Optional.of(
                call.getArgument(0, String.class).contains("TICKET or NO_TICKET") ? "TICKET" : ticketAnswer));
    }

    /** Submits the comment as an Acme agent, waits for background triage (at most 5 s) and returns the ticket. */
    private Ticket submitAndGetTicket(String text) throws Exception {
        String token = bearer(mockMvc, ACME_AGENT);
        String body = mockMvc.perform(post("/comments").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"" + text + "\"}"))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(body, "$.id")).longValue();

        for (int attempt = 0; attempt < 50; attempt++) {
            String triageStatus = JsonPath.read(mockMvc.perform(get("/comments/{id}", id).header(HttpHeaders.AUTHORIZATION, token))
                    .andReturn().getResponse().getContentAsString(), "$.triageStatus");
            if (!"PENDING".equals(triageStatus)) {
                assertThat(triageStatus).isEqualTo("TICKET_CREATED");
                return ticketRepository.findAll().stream()
                        .filter(ticket -> ticket.getCommentId().equals(id))
                        .findFirst().orElseThrow();
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Comment " + id + " was not triaged in time");
    }
}
