package org.neidas.triage.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** A user comment submitted by one tenant. Only its triage status changes after it is saved. */
@Entity
@Table(name = "comments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long tenantId;

    @Column(nullable = false, length = 500)
    private String text;

    @Column(nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now(ZoneOffset.UTC);

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TriageStatus triageStatus = TriageStatus.PENDING;

    /**
     * Creates a new comment with status {@link TriageStatus#PENDING}.
     *
     * @param tenantId the organisation the comment belongs to
     * @param text     the comment text, already validated (rule 1)
     */
    public Comment(Long tenantId, String text) {
        this.tenantId = tenantId;
        this.text = text;
    }
}
