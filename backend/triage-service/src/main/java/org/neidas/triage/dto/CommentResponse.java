package org.neidas.triage.dto;

import org.neidas.triage.model.Comment;
import org.neidas.triage.model.TriageStatus;

import java.time.OffsetDateTime;

/** A comment as returned by the API, including its current triage status. */
public record CommentResponse(Long id, Long tenantId, String text, OffsetDateTime createdAt, TriageStatus triageStatus) {

    public static CommentResponse from(Comment comment) {
        return new CommentResponse(comment.getId(), comment.getTenantId(), comment.getText(),
                comment.getCreatedAt(), comment.getTriageStatus());
    }
}
