package org.neidas.triage.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.neidas.triage.ai.AiClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.neidas.triage.api.TestLogin.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Uses the sample data: Acme (tenant 1) owns comment 1 and ticket 1, Globex (tenant 2) owns ticket 3.
 * The tenant comes from the login token, so putting another tenant's record ID in the request must not work.
 */
@ApiTest
class TenantIsolationTest {

    private static final long ACME_TICKET_ID = 1L;
    private static final long ACME_COMMENT_ID = 1L;

    @Autowired MockMvc mockMvc;
    @MockitoBean AiClient aiClient;

    private String acme;
    private String globex;

    @BeforeEach
    void logIn() throws Exception {
        acme = bearer(mockMvc, ACME_AGENT);
        globex = bearer(mockMvc, GLOBEX_AGENT);
    }

    @Test
    void userCannotReadAnotherTenantsTicketOrCommentById() throws Exception {
        mockMvc.perform(get("/tickets/{id}", ACME_TICKET_ID).header(HttpHeaders.AUTHORIZATION, acme))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantId").value(1));

        mockMvc.perform(get("/tickets/{id}", ACME_TICKET_ID).header(HttpHeaders.AUTHORIZATION, globex))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/comments/{id}", ACME_COMMENT_ID).header(HttpHeaders.AUTHORIZATION, globex))
                .andExpect(status().isNotFound());
    }

    @Test
    void listsContainOnlyOwnTenantsData() throws Exception {
        mockMvc.perform(get("/tickets").header(HttpHeaders.AUTHORIZATION, globex))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].tenantId", everyItem(is(2))))
                .andExpect(jsonPath("$.content[*].title", not(hasItem("Card payment fails at checkout"))));

        mockMvc.perform(get("/comments").header(HttpHeaders.AUTHORIZATION, acme))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].tenantId", everyItem(is(1))));
    }

    @Test
    void tenantHintInRequestIsIgnored() throws Exception {
        // An old-style tenant header or query parameter pointing at Acme does not change whose data Globex sees.
        mockMvc.perform(get("/tickets").header(HttpHeaders.AUTHORIZATION, globex)
                        .header("X-Tenant-Id", "1").param("tenantId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].tenantId", everyItem(is(2))));
    }

    @Test
    void newCommentBelongsToSubmittingUsersTenantOnly() throws Exception {
        String body = mockMvc.perform(post("/comments").header(HttpHeaders.AUTHORIZATION, globex)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"My invoice is missing.\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.tenantId").value(2))
                .andExpect(jsonPath("$.triageStatus").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        Number newId = JsonPath.read(body, "$.id");

        mockMvc.perform(get("/comments/{id}", newId).header(HttpHeaders.AUTHORIZATION, globex))
                .andExpect(status().isOk());
        mockMvc.perform(get("/comments/{id}", newId).header(HttpHeaders.AUTHORIZATION, acme))
                .andExpect(status().isNotFound());
    }
}
