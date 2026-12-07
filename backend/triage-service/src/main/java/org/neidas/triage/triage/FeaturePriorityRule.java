package org.neidas.triage.triage;

import org.neidas.triage.model.Category;
import org.neidas.triage.model.TenantSettings;
import org.springframework.stereotype.Component;

/**
 * Rule 5: a FEATURE ticket gets the priority set by its organisation (LOW unless an admin changed it),
 * whatever priority the model suggested.
 */
@Component
public class FeaturePriorityRule implements TicketRule {

    @Override
    public TicketDraft apply(TicketDraft draft, TenantSettings settings) {
        return draft.category() == Category.FEATURE ? draft.withPriority(settings.featurePriority()) : draft;
    }
}
