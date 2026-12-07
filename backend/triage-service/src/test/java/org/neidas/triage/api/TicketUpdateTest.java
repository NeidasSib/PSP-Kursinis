package org.neidas.triage.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.neidas.triage.ai.AiClient;
import org.neidas.triage.model.Priority;
import org.neidas.triage.repository.TicketRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.neidas.triage.api.TestLogin.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A user may change tickets of their own organisation only. Sample data: ticket 2 is Acme's (FEATURE, LOW). */
@ApiTest
class TicketUpdateTest {

    private static final long ACME_TICKET_ID = 2L;

    @Autowired MockMvc mockMvc;
    @Autowired TicketRepository ticketRepository;
    @MockitoBean AiClient aiClient;

    @BeforeEach
    void resetTicket() {
        var ticket = ticketRepository.findById(ACME_TICKET_ID).orElseThrow();
        ticket.setPriority(Priority.LOW);
        ticketRepository.save(ticket);
    }

    @Test
    void userCanChangeOwnOrganisationsTicket() throws Exception {
        setPriority(ACME_AGENT, ACME_TICKET_ID, "HIGH")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priority").value("HIGH"));

        assertThat(ticketRepository.findById(ACME_TICKET_ID).orElseThrow().getPriority()).isEqualTo(Priority.HIGH);
    }

    @Test
    void userCannotChangeAnotherOrganisationsTicket() throws Exception {
        setPriority(GLOBEX_ADMIN, ACME_TICKET_ID, "HIGH")
                .andExpect(status().isNotFound());

        assertThat(ticketRepository.findById(ACME_TICKET_ID).orElseThrow().getPriority()).isEqualTo(Priority.LOW);
    }

    @Test
    void unknownPriorityIsRejected() throws Exception {
        setPriority(ACME_AGENT, ACME_TICKET_ID, "URGENT").andExpect(status().isBadRequest());
    }

    private ResultActions setPriority(String email, long ticketId, String priority) throws Exception {
        return mockMvc.perform(patch("/tickets/{id}", ticketId)
                .header(HttpHeaders.AUTHORIZATION, bearer(mockMvc, email))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"priority\": \"" + priority + "\"}"));
    }
}
