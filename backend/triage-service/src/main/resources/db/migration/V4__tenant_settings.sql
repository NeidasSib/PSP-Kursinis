-- Per-tenant setting used by the triage rules: the priority given to FEATURE tickets (design document, rule 5).
ALTER TABLE tenants ADD COLUMN feature_priority VARCHAR(20) DEFAULT 'LOW' NOT NULL;
