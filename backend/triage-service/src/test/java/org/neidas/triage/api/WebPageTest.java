package org.neidas.triage.api;

import org.junit.jupiter.api.Test;
import org.neidas.triage.ai.AiClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The browser interface loads without a token, while the data behind it still needs one. */
@ApiTest
class WebPageTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AiClient aiClient;

    @Test
    void pageFilesAreServedWithoutLogin() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk()).andExpect(forwardedUrl("index.html"));
        mockMvc.perform(get("/index.html")).andExpect(status().isOk())
                .andExpect(content().string(containsString("<script src=\"app.js\">")));
        mockMvc.perform(get("/app.js")).andExpect(status().isOk());
        mockMvc.perform(get("/styles.css")).andExpect(status().isOk());
    }

    @Test
    void dataStillRequiresLogin() throws Exception {
        mockMvc.perform(get("/comments")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/tickets")).andExpect(status().isUnauthorized());
    }
}
