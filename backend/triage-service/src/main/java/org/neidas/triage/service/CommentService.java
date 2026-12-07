package org.neidas.triage.service;

import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.CommentRequest;
import org.neidas.triage.dto.CommentResponse;
import org.neidas.triage.model.Comment;
import org.neidas.triage.model.TriageStatus;
import org.neidas.triage.repository.CommentRepository;
import org.neidas.triage.triage.TriageService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** All reads and writes are limited to the tenant given by the caller. */
@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final TriageService triageService;

    /** Saves the comment first, then triages it in the background, so the caller gets PENDING at once. */
    public CommentResponse submit(Long tenantId, CommentRequest request) {
        Comment saved = commentRepository.save(new Comment(tenantId, request.text()));
        try {
            triageService.triageAsync(saved.getId());
        } catch (TaskRejectedException e) {
            // The triage queue is full: the comment is kept, but marked FAILED instead of staying PENDING forever.
            saved.setTriageStatus(TriageStatus.FAILED);
            saved = commentRepository.save(saved);
        }
        return CommentResponse.from(saved);
    }

    public Page<CommentResponse> getComments(Long tenantId, Pageable pageable) {
        return commentRepository.findAllByTenantId(tenantId, pageable).map(CommentResponse::from);
    }

    public CommentResponse getComment(Long tenantId, Long id) {
        return commentRepository.findByIdAndTenantId(id, tenantId)
                .map(CommentResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found: " + id));
    }
}
