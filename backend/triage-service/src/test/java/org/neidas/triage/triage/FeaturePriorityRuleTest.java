package org.neidas.triage.triage;

import org.junit.jupiter.api.Test;
import org.neidas.triage.model.Category;
import org.neidas.triage.model.Priority;
import org.neidas.triage.model.TenantSettings;

import static org.assertj.core.api.Assertions.assertThat;

class FeaturePriorityRuleTest {

    private final FeaturePriorityRule rule = new FeaturePriorityRule();

    @Test
    void featureTicketGetsOrganisationsFeaturePriority() {
        TicketDraft draft = new TicketDraft("Dark mode", Category.FEATURE, Priority.HIGH, "Add dark mode.");

        assertThat(rule.apply(draft, TenantSettings.DEFAULT).priority()).isEqualTo(Priority.LOW);
        assertThat(rule.apply(draft, new TenantSettings(Priority.MEDIUM)).priority()).isEqualTo(Priority.MEDIUM);
    }

    @Test
    void otherCategoriesKeepTheirPriority() {
        TicketDraft draft = new TicketDraft("Crash", Category.BUG, Priority.HIGH, "App crashes.");

        assertThat(rule.apply(draft, new TenantSettings(Priority.LOW))).isEqualTo(draft);
    }
}
