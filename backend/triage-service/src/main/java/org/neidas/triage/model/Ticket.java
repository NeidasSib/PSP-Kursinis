package org.neidas.triage.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** A support ticket created by triage from one comment. A support agent may change its priority later. */
@Entity
@Table(name = "tickets")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long tenantId;

    @Column(nullable = false)
    private Long commentId;

    @Column(nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    @Column(nullable = false, length = 1000)
    private String summary;

    @Column(nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now(ZoneOffset.UTC);

    /**
     * Creates a ticket for a comment, with the same tenant as the comment.
     *
     * @param tenantId  the organisation of the comment
     * @param commentId the comment the ticket was created from
     * @param title     short title
     * @param category  checked category
     * @param priority  priority after the business rules
     * @param summary   one-sentence summary
     */
    public Ticket(Long tenantId, Long commentId, String title, Category category, Priority priority, String summary) {
        this.tenantId = tenantId;
        this.commentId = commentId;
        this.title = title;
        this.category = category;
        this.priority = priority;
        this.summary = summary;
    }
}
