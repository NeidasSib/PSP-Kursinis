package org.neidas.triage.service;

import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.CommentRequest;
import org.neidas.triage.dto.CommentResponse;
import org.neidas.triage.model.Comment;
import org.neidas.triage.model.TriageStatus;
import org.neidas.triage.repository.CommentRepository;
import org.neidas.triage.triage.TriageService;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/** Comments of one tenant. Every method only sees the tenant it is given. */
@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final TriageService triageService;

    /**
     * Saves the comment first, then triages it in the background, so the caller gets {@link TriageStatus#PENDING} at once.
     * If the triage queue is full, the comment is kept but marked {@link TriageStatus#FAILED} instead of staying pending.
     *
     * @param tenantId the caller's tenant
     * @param request  the validated comment (rule 1)
     * @return the saved comment
     */
    public CommentResponse submit(Long tenantId, CommentRequest request) {
        Comment saved = commentRepository.save(new Comment(tenantId, request.text()));
        try {
            triageService.triageAsync(saved.getId());
        } catch (TaskRejectedException e) {
            saved.setTriageStatus(TriageStatus.FAILED);
            saved = commentRepository.save(saved);
        }
        return CommentResponse.from(saved);
    }

    /**
     * @param tenantId the caller's tenant
     * @param pageable page, size and sort order
     * @return one page of the tenant's comments
     */
    public Page<CommentResponse> getComments(Long tenantId, Pageable pageable) {
        return commentRepository.findAllByTenantId(tenantId, pageable).map(CommentResponse::from);
    }

    /**
     * @param tenantId the caller's tenant
     * @param id       comment ID
     * @return the comment, including its current triage status
     * @throws NotFoundException if there is no such comment in this tenant
     */
    public CommentResponse getComment(Long tenantId, Long id) {
        return commentRepository.findByIdAndTenantId(id, tenantId)
                .map(CommentResponse::from)
                .orElseThrow(() -> new NotFoundException("Comment not found: " + id));
    }
}
