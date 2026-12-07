package org.neidas.triage.model;

public enum Category {
    BUG,
    FEATURE,
    BILLING,
    ACCOUNT,
    OTHER;

    /** Rule 4: any value outside the allowed list becomes OTHER. */
    public static Category fromAiValue(String value) {
        if (value == null) return OTHER;
        try {
            return valueOf(value.strip().toUpperCase());
        } catch (IllegalArgumentException e) {
            return OTHER;
        }
    }
}
