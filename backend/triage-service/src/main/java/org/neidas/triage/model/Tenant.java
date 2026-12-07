package org.neidas.triage.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A client organisation. Every user, comment and ticket belongs to exactly one tenant. */
@Entity
@Table(name = "tenants")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Tenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    /** Setting: priority given to FEATURE tickets created by triage. */
    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority featurePriority = Priority.LOW;
}
