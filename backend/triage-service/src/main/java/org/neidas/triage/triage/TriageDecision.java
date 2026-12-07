package org.neidas.triage.triage;

/** The model's answer to "does this comment need a ticket?" after rule 3. */
public enum TriageDecision {
    TICKET,
    NO_TICKET,
    UNRECOGNISED
}
