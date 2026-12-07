package org.neidas.triage.triage;

import org.neidas.triage.model.Category;
import org.neidas.triage.model.Priority;
import org.neidas.triage.model.TenantSettings;
import org.springframework.stereotype.Component;

/**
 * Rule 7: a billing problem concerns the customer's money, so a BILLING ticket never gets LOW priority.
 * LOW is raised to MEDIUM; MEDIUM and HIGH stay as they are.
 */
@Component
public class BillingPriorityRule implements TicketRule {

    @Override
    public TicketDraft apply(TicketDraft draft, TenantSettings settings) {
        return draft.category() == Category.BILLING && draft.priority() == Priority.LOW
                ? draft.withPriority(Priority.MEDIUM)
                : draft;
    }
}
