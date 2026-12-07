package org.neidas.triage.api;

import org.junit.jupiter.api.Test;
import org.neidas.triage.ai.AiClient;
import org.neidas.triage.model.Priority;
import org.neidas.triage.model.Ticket;
import org.neidas.triage.repository.TicketRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.neidas.triage.api.TestLogin.ACME_AGENT;
import static org.neidas.triage.api.TestTriage.modelAlwaysAnswers;
import static org.neidas.triage.api.TestTriage.submitAndGetTicket;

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
        modelAlwaysAnswers(aiClient,
                "TITLE: Invoice wrong\nCATEGORY: billing\nPRIORITY: low\nSUMMARY: The invoice shows the wrong company name.");

        Ticket ticket = submitAndGetTicket(mockMvc, ticketRepository, ACME_AGENT, "My invoice shows the wrong company name.");

        assertThat(ticket.getPriority()).isEqualTo(Priority.MEDIUM);
    }

    @Test
    void featureTicketStillFollowsTheOrganisationSetting() throws Exception {
        modelAlwaysAnswers(aiClient,
                "TITLE: Add dark mode\nCATEGORY: feature\nPRIORITY: high\nSUMMARY: User requests a dark mode option.");

        Ticket ticket = submitAndGetTicket(mockMvc, ticketRepository, ACME_AGENT, "Love the app, but please add dark mode");

        assertThat(ticket.getPriority()).isEqualTo(Priority.LOW);
    }
}
