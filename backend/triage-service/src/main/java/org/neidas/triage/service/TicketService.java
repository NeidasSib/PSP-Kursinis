package org.neidas.triage.service;

import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.TicketResponse;
import org.neidas.triage.repository.TicketRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** All reads are limited to the tenant given by the caller. */
@Service
@RequiredArgsConstructor
public class TicketService {

    private final TenantService tenantService;
    private final TicketRepository ticketRepository;

    public Page<TicketResponse> getTickets(Long tenantId, Pageable pageable) {
        tenantService.requireExisting(tenantId);
        return ticketRepository.findAllByTenantId(tenantId, pageable).map(TicketResponse::from);
    }

    public TicketResponse getTicket(Long tenantId, Long id) {
        tenantService.requireExisting(tenantId);
        return ticketRepository.findByIdAndTenantId(id, tenantId)
                .map(TicketResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found: " + id));
    }
}
