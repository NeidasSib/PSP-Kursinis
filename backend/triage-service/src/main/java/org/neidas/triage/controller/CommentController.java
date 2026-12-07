package org.neidas.triage.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.CommentRequest;
import org.neidas.triage.dto.CommentResponse;
import org.neidas.triage.security.CurrentUser;
import org.neidas.triage.service.CommentService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Comments of the caller's organisation. The tenant always comes from the caller's token, never from the request. */
@RestController
@RequestMapping("/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    /** {@code POST /comments}: 202 with status PENDING; triage continues in the background. 400 for invalid text. */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CommentResponse submitComment(CurrentUser user, @RequestBody @Valid CommentRequest request) {
        return commentService.submit(user.tenantId(), request);
    }

    /** {@code GET /comments}: one page of the organisation's comments. */
    @GetMapping
    public Page<CommentResponse> getComments(CurrentUser user, Pageable pageable) {
        return commentService.getComments(user.tenantId(), pageable);
    }

    /** {@code GET /comments/{id}}: the comment and its triage status, or 404 if it is not in the caller's organisation. */
    @GetMapping("/{id}")
    public CommentResponse getComment(CurrentUser user, @PathVariable Long id) {
        return commentService.getComment(user.tenantId(), id);
    }
}
