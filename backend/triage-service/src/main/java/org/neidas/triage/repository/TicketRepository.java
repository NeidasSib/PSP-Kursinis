package org.neidas.triage.repository;

import org.neidas.triage.model.Ticket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Tickets. The API only uses the tenant-filtered queries. */
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Page<Ticket> findAllByTenantId(Long tenantId, Pageable pageable);

    Optional<Ticket> findByIdAndTenantId(Long id, Long tenantId);
}
