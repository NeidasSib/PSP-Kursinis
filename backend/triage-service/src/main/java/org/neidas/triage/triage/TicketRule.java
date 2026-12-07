package org.neidas.triage.triage;

import org.neidas.triage.model.TenantSettings;

/**
 * A business rule applied to every ticket draft after the AI answer was checked, before the ticket is saved.
 * Each rule is its own class, so a new rule is added as a new class without changing TriageService or other rules.
 * Spring collects all implementations and TriageService applies them one after another; their order is not defined,
 * so each rule must be independent of the others.
 */
public interface TicketRule {

    /**
     * @param draft    the checked draft, possibly already changed by other rules
     * @param settings settings of the organisation the comment belongs to
     * @return the draft to save: the same draft if the rule does not apply, otherwise a changed copy
     */
    TicketDraft apply(TicketDraft draft, TenantSettings settings);
}
