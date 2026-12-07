package org.neidas.triage.model;

public enum Role {
    /** Manages the organisation: everything an agent can do, plus changing the organisation's settings. */
    ADMIN,
    /** Support staff: submits and reads comments, reads and updates tickets. */
    AGENT
}
