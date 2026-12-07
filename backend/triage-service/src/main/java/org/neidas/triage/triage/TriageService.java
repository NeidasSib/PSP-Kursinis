package org.neidas.triage.triage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.neidas.triage.ai.AiClient;
import org.neidas.triage.model.Comment;
import org.neidas.triage.model.TenantSettings;
import org.neidas.triage.model.Ticket;
import org.neidas.triage.model.TriageStatus;
import org.neidas.triage.repository.CommentRepository;
import org.neidas.triage.repository.TicketRepository;
import org.neidas.triage.service.TenantSettingsService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Main module. Gives a saved comment its final status and, when needed, creates a checked ticket.
 * Possible outcomes: {@link TriageStatus#TICKET_CREATED}, {@link TriageStatus#NO_TICKET} or {@link TriageStatus#FAILED}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TriageService {

    private final AiClient aiClient;
    private final TriagePromptBuilder promptBuilder;
    private final TriageResponseParser responseParser;
    private final CommentRepository commentRepository;
    private final TicketRepository ticketRepository;
    private final TenantSettingsService settingsService;
    private final List<TicketRule> ticketRules;

    /**
     * Triages the comment on the separate triage thread pool, so the caller does not wait for the AI service.
     *
     * @param commentId ID of a comment that is already saved
     */
    @Async(TriageExecutorConfig.TRIAGE_EXECUTOR)
    public void triageAsync(Long commentId) {
        triage(commentId);
    }

    /**
     * Decides the comment's final status, creates the ticket if one is needed and saves the comment.
     * Does nothing if the comment does not exist.
     *
     * @param commentId ID of a comment that is already saved
     */
    public void triage(Long commentId) {
        commentRepository.findById(commentId).ifPresent(comment -> {
            comment.setTriageStatus(decideStatus(comment));
            commentRepository.save(comment);
        });
    }

    private TriageStatus decideStatus(Comment comment) {
        try {
            return switch (askForDecision(comment)) {
                case TICKET -> createTicket(comment);
                case NO_TICKET -> TriageStatus.NO_TICKET;
                case UNRECOGNISED -> TriageStatus.FAILED;
            };
        } catch (RuntimeException e) {
            log.error("Triage of comment {} failed", comment.getId(), e);
            return TriageStatus.FAILED;
        }
    }

    /** First AI call. No answer at all (rule 6) is treated like an answer that is neither TICKET nor NO_TICKET (rule 3). */
    private TriageDecision askForDecision(Comment comment) {
        return aiClient.complete(promptBuilder.decisionPrompt(comment.getText()))
                .map(responseParser::parseDecision)
                .orElse(TriageDecision.UNRECOGNISED);
    }

    /** Second AI call. The fields are checked (rules 4 and 6), then the business rules decide the final values. */
    private TriageStatus createTicket(Comment comment) {
        Optional<TicketDraft> draft = aiClient.complete(promptBuilder.ticketPrompt(comment.getText()))
                .flatMap(responseParser::parseTicket);
        if (draft.isEmpty()) {
            return TriageStatus.FAILED;
        }
        TicketDraft checked = applyRules(draft.get(), settingsService.settingsFor(comment.getTenantId()));
        ticketRepository.save(toTicket(comment, checked));
        return TriageStatus.TICKET_CREATED;
    }

    private TicketDraft applyRules(TicketDraft draft, TenantSettings settings) {
        TicketDraft result = draft;
        for (TicketRule rule : ticketRules) {
            result = rule.apply(result, settings);
        }
        return result;
    }

    private static Ticket toTicket(Comment comment, TicketDraft draft) {
        return new Ticket(comment.getTenantId(), comment.getId(),
                draft.title(), draft.category(), draft.priority(), draft.summary());
    }
}
