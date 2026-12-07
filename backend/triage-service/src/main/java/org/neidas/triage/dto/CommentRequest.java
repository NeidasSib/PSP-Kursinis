package org.neidas.triage.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Rule 1: empty, whitespace-only or longer than 500 characters is rejected with HTTP 400. */
public record CommentRequest(
        @NotBlank(message = "Comment can't be empty")
        @Size(max = 500, message = "Comment must be at most 500 characters")
        String text) {
}
