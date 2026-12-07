package org.neidas.triage.api;

import org.junit.jupiter.api.Test;
import org.neidas.triage.ai.AiClient;
import org.neidas.triage.controller.TenantHeader;
import org.neidas.triage.repository.CommentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Rule 1: invalid comments get HTTP 400, are not saved and never reach the AI. */
@SpringBootTest
@AutoConfigureMockMvc
class CommentValidationTest {

    @Autowired MockMvc mockMvc;
    @Autowired CommentRepository commentRepository;
    @MockitoBean AiClient aiClient;

    @Test
    void tooLongOrBlankCommentIsRejected() throws Exception {
        long before = commentRepository.count();

        submit("a".repeat(501));
        submit("   ");
        submit("");

        assertThat(commentRepository.count()).isEqualTo(before);
        verifyNoInteractions(aiClient);
    }

    private void submit(String text) throws Exception {
        mockMvc.perform(post("/comments").header(TenantHeader.NAME, "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"" + text + "\"}"))
                .andExpect(status().isBadRequest());
    }
}
