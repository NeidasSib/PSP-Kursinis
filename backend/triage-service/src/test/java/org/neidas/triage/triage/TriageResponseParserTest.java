package org.neidas.triage.triage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.neidas.triage.model.Category;
import org.neidas.triage.model.Priority;

import static org.assertj.core.api.Assertions.assertThat;

class TriageResponseParserTest {

    private final TriageResponseParser parser = new TriageResponseParser();

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "TICKET | TICKET",
            "  ticket  | TICKET",
            "Yes, TICKET. | TICKET",
            "NO_TICKET | NO_TICKET",
            "no_ticket | NO_TICKET",
            "I am not sure what this means. | UNRECOGNISED",
            "'' | UNRECOGNISED"
    })
    void parseDecision(String answer, TriageDecision expected) {
        assertThat(parser.parseDecision(answer)).isEqualTo(expected);
    }

    @Test
    void parseTicket_unknownCategoryAndPriority_useDefaults() {
        var draft = parser.parseTicket("TITLE: Slow page\nCATEGORY: performance\nPRIORITY: urgent\nSUMMARY: Page is slow.");

        assertThat(draft).hasValueSatisfying(d -> {
            assertThat(d.category()).isEqualTo(Category.OTHER);
            assertThat(d.priority()).isEqualTo(Priority.MEDIUM);
        });
    }

    @Test
    void parseTicket_onlySummary_usesItAsTitle() {
        var draft = parser.parseTicket("CATEGORY: bug\nSUMMARY: App crashes on start.");

        assertThat(draft).hasValueSatisfying(d -> assertThat(d.title()).isEqualTo("App crashes on start."));
    }

    @Test
    void parseTicket_noTitleAndNoSummary_isEmpty() {
        assertThat(parser.parseTicket("some garbled output")).isEmpty();
    }
}
