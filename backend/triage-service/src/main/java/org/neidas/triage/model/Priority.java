package org.neidas.triage.model;

public enum Priority {
    LOW,
    MEDIUM,
    HIGH;

    /** Rule 4: any value outside the allowed list becomes MEDIUM. */
    public static Priority fromAiValue(String value) {
        if (value == null) return MEDIUM;
        try {
            return valueOf(value.strip().toUpperCase());
        } catch (IllegalArgumentException e) {
            return MEDIUM;
        }
    }
}
