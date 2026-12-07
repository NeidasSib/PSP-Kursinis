package org.neidas.triage.api;

import org.junit.jupiter.api.Test;
import org.neidas.triage.ai.AiClient;
import org.neidas.triage.controller.TenantHeader;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Uses the sample data from data.sql: tenant 1 (Acme) owns ticket 1, tenant 2 (Globex) owns ticket 3.
 * Separation is done by the service/repository layer, not by the client.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TenantIsolationTest {

    private static final String ACME = "1";
    private static final String GLOBEX = "2";
    private static final long ACME_TICKET_ID = 1L;
    private static final long ACME_COMMENT_ID = 1L;

    @Autowired MockMvc mockMvc;
    @MockitoBean AiClient aiClient;

    @Test
    void tenantCannotReadAnotherTenantsTicketOrComment() throws Exception {
        mockMvc.perform(get("/tickets/{id}", ACME_TICKET_ID).header(TenantHeader.NAME, ACME))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantId").value(1));

        mockMvc.perform(get("/tickets/{id}", ACME_TICKET_ID).header(TenantHeader.NAME, GLOBEX))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/comments/{id}", ACME_COMMENT_ID).header(TenantHeader.NAME, GLOBEX))
                .andExpect(status().isNotFound());
    }

    @Test
    void listsContainOnlyOwnTenantsData() throws Exception {
        mockMvc.perform(get("/tickets").header(TenantHeader.NAME, GLOBEX))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].tenantId", everyItem(is(2))))
                .andExpect(jsonPath("$.content[*].title", not(hasItem("Card payment fails at checkout"))));

        mockMvc.perform(get("/comments").header(TenantHeader.NAME, ACME))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].tenantId", everyItem(is(1))));
    }

    @Test
    void newCommentBelongsToSubmittingTenantOnly() throws Exception {
        String body = mockMvc.perform(post("/comments").header(TenantHeader.NAME, GLOBEX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"My invoice is missing.\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.tenantId").value(2))
                .andExpect(jsonPath("$.triageStatus").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        long newId = Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(get("/comments/{id}", newId).header(TenantHeader.NAME, GLOBEX))
                .andExpect(status().isOk());
        mockMvc.perform(get("/comments/{id}", newId).header(TenantHeader.NAME, ACME))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingOrUnknownTenantIsRejected() throws Exception {
        mockMvc.perform(get("/tickets")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/tickets").header(TenantHeader.NAME, "99")).andExpect(status().isNotFound());
    }
}
