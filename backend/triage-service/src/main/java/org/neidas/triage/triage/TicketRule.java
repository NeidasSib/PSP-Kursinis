package org.neidas.triage.triage;

import org.neidas.triage.model.TenantSettings;

/**
 * A business rule applied to every ticket draft after the AI answer was checked, before the ticket is saved.
 * Each rule is its own class, so a new rule is added as a new class without changing TriageService or other rules.
 * Spring collects all implementations and TriageService applies them in order.
 */
public interface TicketRule {

    TicketDraft apply(TicketDraft draft, TenantSettings settings);
}
