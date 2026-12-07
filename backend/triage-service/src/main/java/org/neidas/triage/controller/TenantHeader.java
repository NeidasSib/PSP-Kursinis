package org.neidas.triage.controller;

/** Every comment and ticket request must say which client it is made for. */
public final class TenantHeader {

    public static final String NAME = "X-Tenant-Id";

    private TenantHeader() {
    }
}
