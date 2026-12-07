package org.neidas.triage.model;

/** The settings of one tenant that change how its comments are triaged. */
public record TenantSettings(Priority featurePriority) {

    public static final TenantSettings DEFAULT = new TenantSettings(Priority.LOW);

    public static TenantSettings of(Tenant tenant) {
        return new TenantSettings(tenant.getFeaturePriority());
    }
}
