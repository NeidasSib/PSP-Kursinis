package org.neidas.triage.model;

/** Where a comment is in triage. Every comment starts as {@link #PENDING} and ends in one of the other three. */
public enum TriageStatus {
    /** Saved and waiting for, or in, background triage. */
    PENDING,
    /** A ticket was created for the comment. */
    TICKET_CREATED,
    /** The comment needs no ticket, for example pure praise. */
    NO_TICKET,
    /** No reliable decision: the AI service failed or its answer did not pass the checks. No ticket was created. */
    FAILED
}
