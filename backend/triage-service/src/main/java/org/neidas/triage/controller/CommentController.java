package org.neidas.triage.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.CommentRequest;
import org.neidas.triage.dto.CommentResponse;
import org.neidas.triage.service.CommentService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CommentResponse submitComment(@RequestHeader(TenantHeader.NAME) Long tenantId,
                                         @RequestBody @Valid CommentRequest request) {
        return commentService.submit(tenantId, request);
    }

    @GetMapping
    public Page<CommentResponse> getComments(@RequestHeader(TenantHeader.NAME) Long tenantId, Pageable pageable) {
        return commentService.getComments(tenantId, pageable);
    }

    @GetMapping("/{id}")
    public CommentResponse getComment(@RequestHeader(TenantHeader.NAME) Long tenantId, @PathVariable Long id) {
        return commentService.getComment(tenantId, id);
    }
}
