package org.neidas.triage.model;

/**
 * The settings of one tenant that change how its comments are triaged.
 *
 * @param featurePriority priority given to FEATURE tickets (rule 5)
 */
public record TenantSettings(Priority featurePriority) {

    /** Settings of a new organisation. */
    public static final TenantSettings DEFAULT = new TenantSettings(Priority.LOW);

    public static TenantSettings of(Tenant tenant) {
        return new TenantSettings(tenant.getFeaturePriority());
    }
}
