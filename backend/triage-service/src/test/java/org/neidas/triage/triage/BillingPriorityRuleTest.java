package org.neidas.triage.triage;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.neidas.triage.model.Category;
import org.neidas.triage.model.Priority;
import org.neidas.triage.model.TenantSettings;

import static org.assertj.core.api.Assertions.assertThat;

class BillingPriorityRuleTest {

    private final BillingPriorityRule rule = new BillingPriorityRule();

    @ParameterizedTest(name = "{0} {1} -> {2}")
    @CsvSource({
            "BILLING, LOW,    MEDIUM",
            "BILLING, MEDIUM, MEDIUM",
            "BILLING, HIGH,   HIGH",
            "BUG,     LOW,    LOW",
            "FEATURE, LOW,    LOW",
            "ACCOUNT, LOW,    LOW"})
    void billingTicketIsNeverLow(Category category, Priority suggested, Priority expected) {
        TicketDraft draft = new TicketDraft("Title", category, suggested, "Summary.");

        TicketDraft result = rule.apply(draft, TenantSettings.DEFAULT);

        assertThat(result.priority()).isEqualTo(expected);
        assertThat(result.category()).isEqualTo(category);
        assertThat(result.title()).isEqualTo("Title");
        assertThat(result.summary()).isEqualTo("Summary.");
    }
}
