package org.neidas.triage.service;

import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.CommentRequest;
import org.neidas.triage.dto.CommentResponse;
import org.neidas.triage.model.Comment;
import org.neidas.triage.repository.CommentRepository;
import org.neidas.triage.triage.TriageService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** All reads and writes are limited to the tenant given by the caller. */
@Service
@RequiredArgsConstructor
public class CommentService {

    private final TenantService tenantService;
    private final CommentRepository commentRepository;
    private final TriageService triageService;

    /** Saves the comment first, then triages it in the background, so the caller gets PENDING at once. */
    public CommentResponse submit(Long tenantId, CommentRequest request) {
        tenantService.requireExisting(tenantId);
        Comment saved = commentRepository.save(new Comment(tenantId, request.text()));
        triageService.triageAsync(saved.getId());
        return CommentResponse.from(saved);
    }

    public Page<CommentResponse> getComments(Long tenantId, Pageable pageable) {
        tenantService.requireExisting(tenantId);
        return commentRepository.findAllByTenantId(tenantId, pageable).map(CommentResponse::from);
    }

    public CommentResponse getComment(Long tenantId, Long id) {
        tenantService.requireExisting(tenantId);
        return commentRepository.findByIdAndTenantId(id, tenantId)
                .map(CommentResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found: " + id));
    }
}
