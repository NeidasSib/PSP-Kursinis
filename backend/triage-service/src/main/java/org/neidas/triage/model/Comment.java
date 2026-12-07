package org.neidas.triage.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "comments")
@Getter
@Setter
@NoArgsConstructor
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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TriageStatus triageStatus = TriageStatus.PENDING;

    public Comment(Long tenantId, String text) {
        this.tenantId = tenantId;
        this.text = text;
    }
}
