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

/** The tenant always comes from the caller's token (CurrentUser), never from the request. */
@RestController
@RequestMapping("/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CommentResponse submitComment(CurrentUser user, @RequestBody @Valid CommentRequest request) {
        return commentService.submit(user.tenantId(), request);
    }

    @GetMapping
    public Page<CommentResponse> getComments(CurrentUser user, Pageable pageable) {
        return commentService.getComments(user.tenantId(), pageable);
    }

    @GetMapping("/{id}")
    public CommentResponse getComment(CurrentUser user, @PathVariable Long id) {
        return commentService.getComment(user.tenantId(), id);
    }
}
