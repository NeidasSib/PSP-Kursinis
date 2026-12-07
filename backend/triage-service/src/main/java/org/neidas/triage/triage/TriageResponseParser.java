package org.neidas.triage.triage;

import org.neidas.triage.model.Category;
import org.neidas.triage.model.Priority;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Turns free-text AI answers into checked values. Never trusts the answer as-is. */
@Component
public class TriageResponseParser {

    static final int MAX_TITLE_LENGTH = 120;
    static final int MAX_SUMMARY_LENGTH = 1000;

    /** Rule 3: NO_TICKET wins, then TICKET; anything else is unrecognised. */
    public TriageDecision parseDecision(String answer) {
        String normalised = answer == null ? "" : answer.strip().toUpperCase();
        if (normalised.contains("NO_TICKET")) return TriageDecision.NO_TICKET;
        if (normalised.contains("TICKET")) return TriageDecision.TICKET;
        return TriageDecision.UNRECOGNISED;
    }

    /**
     * Rule 4: category and priority fall back to OTHER / MEDIUM.
     * With neither a title nor a summary there is no ticket (empty result).
     * If only one of them is present, it is used for the other as well.
     */
    public Optional<TicketDraft> parseTicket(String answer) {
        if (answer == null) return Optional.empty();

        String title = null;
        String summary = null;
        String category = null;
        String priority = null;
        for (String line : answer.split("\\R")) {
            String trimmed = line.strip();
            String upper = trimmed.toUpperCase();
            if (upper.startsWith("TITLE:")) title = valueAfterColon(trimmed);
            else if (upper.startsWith("CATEGORY:")) category = valueAfterColon(trimmed);
            else if (upper.startsWith("PRIORITY:")) priority = valueAfterColon(trimmed);
            else if (upper.startsWith("SUMMARY:")) summary = valueAfterColon(trimmed);
        }

        if (title == null && summary == null) return Optional.empty();
        if (title == null) title = summary;
        if (summary == null) summary = title;

        return Optional.of(new TicketDraft(
                shorten(title, MAX_TITLE_LENGTH),
                Category.fromAiValue(category),
                Priority.fromAiValue(priority),
                shorten(summary, MAX_SUMMARY_LENGTH)));
    }

    private static String valueAfterColon(String line) {
        String value = line.substring(line.indexOf(':') + 1).strip();
        return value.isEmpty() ? null : value;
    }

    private static String shorten(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
