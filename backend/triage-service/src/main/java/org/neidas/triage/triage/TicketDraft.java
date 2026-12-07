package org.neidas.triage.triage;

import org.neidas.triage.model.Category;
import org.neidas.triage.model.Priority;

/** Ticket fields taken from the AI answer after they were checked against the allowed values. */
public record TicketDraft(String title, Category category, Priority priority, String summary) {

    /** @return a copy with another priority; drafts are never changed in place */
    public TicketDraft withPriority(Priority newPriority) {
        return new TicketDraft(title, category, newPriority, summary);
    }
}
