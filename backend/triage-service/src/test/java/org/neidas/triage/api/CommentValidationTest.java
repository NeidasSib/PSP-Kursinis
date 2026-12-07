package org.neidas.triage.api;

import org.junit.jupiter.api.Test;
import org.neidas.triage.ai.AiClient;
import org.neidas.triage.repository.CommentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.neidas.triage.api.TestLogin.ACME_AGENT;
import static org.neidas.triage.api.TestLogin.bearer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Rule 1: invalid comments get HTTP 400, are not saved and never reach the AI. */
@ApiTest
class CommentValidationTest {

    @Autowired MockMvc mockMvc;
    @Autowired CommentRepository commentRepository;
    @MockitoBean AiClient aiClient;

    @Test
    void tooLongOrBlankCommentIsRejected() throws Exception {
        String token = bearer(mockMvc, ACME_AGENT);
        long before = commentRepository.count();

        submit(token, "a".repeat(501));
        submit(token, "   ");
        submit(token, "");

        assertThat(commentRepository.count()).isEqualTo(before);
        verifyNoInteractions(aiClient);
    }

    private void submit(String token, String text) throws Exception {
        mockMvc.perform(post("/comments").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"" + text + "\"}"))
                .andExpect(status().isBadRequest());
    }
}
