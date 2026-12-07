package org.neidas.triage.repository;

import org.neidas.triage.model.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

/** Client organisations and their settings. */
public interface TenantRepository extends JpaRepository<Tenant, Long> {
}
