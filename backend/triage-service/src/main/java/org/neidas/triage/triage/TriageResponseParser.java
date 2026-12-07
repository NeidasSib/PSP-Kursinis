package org.neidas.triage.triage;

import org.neidas.triage.model.Category;
import org.neidas.triage.model.Priority;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Turns free-text AI answers into checked values. Never trusts the answer as it is. */
@Component
public class TriageResponseParser {

    static final int MAX_TITLE_LENGTH = 120;
    static final int MAX_SUMMARY_LENGTH = 1000;

    private static final String TITLE = "TITLE";
    private static final String CATEGORY = "CATEGORY";
    private static final String PRIORITY = "PRIORITY";
    private static final String SUMMARY = "SUMMARY";

    /**
     * Rule 3: reads the answer to the decision prompt. NO_TICKET wins over TICKET.
     *
     * @param answer the model's answer, may be {@code null}
     * @return {@link TriageDecision#UNRECOGNISED} if the answer contains neither word
     */
    public TriageDecision parseDecision(String answer) {
        String normalised = answer == null ? "" : answer.strip().toUpperCase();
        if (normalised.contains("NO_TICKET")) {
            return TriageDecision.NO_TICKET;
        }
        if (normalised.contains("TICKET")) {
            return TriageDecision.TICKET;
        }
        return TriageDecision.UNRECOGNISED;
    }

    /**
     * Rule 4: reads the {@code TITLE / CATEGORY / PRIORITY / SUMMARY} lines of the answer to the ticket prompt.
     * A category or priority outside the allowed values becomes {@link Category#OTHER} / {@link Priority#MEDIUM}.
     * If only the title or only the summary is present, it is used for both.
     *
     * @param answer the model's answer, may be {@code null}
     * @return the checked draft, or empty if the answer has neither a title nor a summary
     */
    public Optional<TicketDraft> parseTicket(String answer) {
        if (answer == null) {
            return Optional.empty();
        }
        Map<String, String> fields = fieldsOf(answer);
        String title = fields.getOrDefault(TITLE, fields.get(SUMMARY));
        if (title == null) {
            return Optional.empty();
        }
        String summary = fields.getOrDefault(SUMMARY, title);

        return Optional.of(new TicketDraft(
                shorten(title, MAX_TITLE_LENGTH),
                parseOrDefault(Category.class, fields.get(CATEGORY), Category.OTHER),
                parseOrDefault(Priority.class, fields.get(PRIORITY), Priority.MEDIUM),
                shorten(summary, MAX_SUMMARY_LENGTH)));
    }

    /** "NAME: value" lines as an upper-case name to value map. Lines without a colon or a value are skipped. */
    private static Map<String, String> fieldsOf(String answer) {
        Map<String, String> fields = new HashMap<>();
        for (String line : answer.split("\\R")) {
            int colon = line.indexOf(':');
            if (colon < 0) {
                continue;
            }
            String value = line.substring(colon + 1).strip();
            if (!value.isEmpty()) {
                fields.put(line.substring(0, colon).strip().toUpperCase(), value);
            }
        }
        return fields;
    }

    private static <E extends Enum<E>> E parseOrDefault(Class<E> type, String value, E fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value.strip().toUpperCase());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private static String shorten(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
