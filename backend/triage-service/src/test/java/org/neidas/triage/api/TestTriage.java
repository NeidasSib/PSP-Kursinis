package org.neidas.triage.api;

import com.jayway.jsonpath.JsonPath;
import org.neidas.triage.ai.AiClient;
import org.neidas.triage.model.Ticket;
import org.neidas.triage.repository.TicketRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.neidas.triage.api.TestLogin.bearer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Submits comments through the API and waits for background triage, with the model mocked. */
final class TestTriage {

    private static final String DECISION_PROMPT_MARKER = "TICKET or NO_TICKET";
    private static final int MAX_POLLS = 50;
    private static final long POLL_INTERVAL_MS = 100;

    private TestTriage() {
    }

    /** The mocked model answers TICKET to every decision prompt and {@code ticketAnswer} to every ticket prompt. */
    static void modelAlwaysAnswers(AiClient aiClient, String ticketAnswer) {
        when(aiClient.complete(anyString())).thenAnswer(call -> Optional.of(
                call.getArgument(0, String.class).contains(DECISION_PROMPT_MARKER) ? "TICKET" : ticketAnswer));
    }

    /**
     * Submits the comment as the given user, waits until triage created a ticket (at most 5 s) and returns it.
     *
     * @throws AssertionError if the comment is not triaged in time or ends without a ticket
     */
    static Ticket submitAndGetTicket(MockMvc mockMvc, TicketRepository ticketRepository, String email, String text)
            throws Exception {
        String token = bearer(mockMvc, email);
        String body = mockMvc.perform(post("/comments").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"" + text + "\"}"))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long commentId = ((Number) JsonPath.read(body, "$.id")).longValue();

        for (int poll = 0; poll < MAX_POLLS; poll++) {
            String triageStatus = JsonPath.read(mockMvc.perform(get("/comments/{id}", commentId)
                            .header(HttpHeaders.AUTHORIZATION, token))
                    .andReturn().getResponse().getContentAsString(), "$.triageStatus");
            if (!"PENDING".equals(triageStatus)) {
                assertThat(triageStatus).isEqualTo("TICKET_CREATED");
                return ticketRepository.findAll().stream()
                        .filter(ticket -> ticket.getCommentId().equals(commentId))
                        .findFirst().orElseThrow();
            }
            Thread.sleep(POLL_INTERVAL_MS);
        }
        throw new AssertionError("Comment " + commentId + " was not triaged in time");
    }
}
