package org.neidas.triage.dto;

import org.neidas.triage.model.Category;
import org.neidas.triage.model.Priority;
import org.neidas.triage.model.Ticket;

import java.time.OffsetDateTime;

/** A ticket as returned by the API. */
public record TicketResponse(Long id, Long tenantId, String title, Category category, Priority priority,
                             String summary, Long commentId, OffsetDateTime createdAt) {

    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(ticket.getId(), ticket.getTenantId(), ticket.getTitle(), ticket.getCategory(),
                ticket.getPriority(), ticket.getSummary(), ticket.getCommentId(), ticket.getCreatedAt());
    }
}
