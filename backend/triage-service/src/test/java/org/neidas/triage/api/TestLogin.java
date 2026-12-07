package org.neidas.triage.api;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Logs in as one of the sample users (V3__users.sql) and returns the Authorization header value. */
final class TestLogin {

    static final String ACME_ADMIN = "admin@acme.test";
    static final String ACME_AGENT = "agent@acme.test";
    static final String GLOBEX_ADMIN = "admin@globex.test";
    static final String GLOBEX_AGENT = "agent@globex.test";
    static final String SAMPLE_PASSWORD = "demo1234";

    private TestLogin() {
    }

    static String bearer(MockMvc mockMvc, String email) throws Exception {
        String body = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"" + email + "\", \"password\": \"" + SAMPLE_PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.accessToken");
    }
}
