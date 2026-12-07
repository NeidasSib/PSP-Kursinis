package org.neidas.triage.triage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.neidas.triage.ai.AiClient;
import org.neidas.triage.model.Category;
import org.neidas.triage.model.Comment;
import org.neidas.triage.model.Priority;
import org.neidas.triage.model.Ticket;
import org.neidas.triage.model.TriageStatus;
import org.neidas.triage.repository.CommentRepository;
import org.neidas.triage.repository.TicketRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Main module. Gives a saved comment its final status and, when needed, creates a checked ticket.
 * Possible outcomes: TICKET_CREATED, NO_TICKET or FAILED.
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

    @Async
    public void triageAsync(Long commentId) {
        triage(commentId);
    }

    public void triage(Long commentId) {
        commentRepository.findById(commentId).ifPresent(comment -> {
            comment.setTriageStatus(decideStatus(comment));
            commentRepository.save(comment);
        });
    }

    private TriageStatus decideStatus(Comment comment) {
        try {
            // Rule 6: no answer from the AI service means FAILED.
            Optional<String> decisionAnswer = aiClient.complete(promptBuilder.decisionPrompt(comment.getText()));
            if (decisionAnswer.isEmpty()) return TriageStatus.FAILED;

            // Rule 3
            switch (responseParser.parseDecision(decisionAnswer.get())) {
                case NO_TICKET -> { return TriageStatus.NO_TICKET; }
                case UNRECOGNISED -> { return TriageStatus.FAILED; }
                case TICKET -> { /* continue with the second call */ }
            }

            Optional<String> ticketAnswer = aiClient.complete(promptBuilder.ticketPrompt(comment.getText()));
            if (ticketAnswer.isEmpty()) return TriageStatus.FAILED;

            // Rule 4
            Optional<TicketDraft> draft = responseParser.parseTicket(ticketAnswer.get());
            if (draft.isEmpty()) return TriageStatus.FAILED;

            ticketRepository.save(toTicket(comment, applyPriorityRule(draft.get())));
            return TriageStatus.TICKET_CREATED;
        } catch (RuntimeException e) {
            log.error("Triage of comment {} failed", comment.getId(), e);
            return TriageStatus.FAILED;
        }
    }

    /** Rule 5: feature requests are always LOW priority, whatever the model said. */
    static TicketDraft applyPriorityRule(TicketDraft draft) {
        return draft.category() == Category.FEATURE ? draft.withPriority(Priority.LOW) : draft;
    }

    private static Ticket toTicket(Comment comment, TicketDraft draft) {
        Ticket ticket = new Ticket();
        ticket.setTenantId(comment.getTenantId());
        ticket.setCommentId(comment.getId());
        ticket.setTitle(draft.title());
        ticket.setCategory(draft.category());
        ticket.setPriority(draft.priority());
        ticket.setSummary(draft.summary());
        return ticket;
    }
}
