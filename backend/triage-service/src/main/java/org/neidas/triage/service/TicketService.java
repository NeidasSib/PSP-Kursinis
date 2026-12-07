package org.neidas.triage.service;

import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.TicketResponse;
import org.neidas.triage.dto.TicketUpdateRequest;
import org.neidas.triage.model.Ticket;
import org.neidas.triage.repository.TicketRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** All reads and changes are limited to the tenant given by the caller. */
@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;

    public Page<TicketResponse> getTickets(Long tenantId, Pageable pageable) {
        return ticketRepository.findAllByTenantId(tenantId, pageable).map(TicketResponse::from);
    }

    public TicketResponse getTicket(Long tenantId, Long id) {
        return TicketResponse.from(findOwnTicket(tenantId, id));
    }

    /** Another tenant's ticket is "not found", exactly like a ticket that does not exist. */
    @Transactional
    public TicketResponse updateTicket(Long tenantId, Long id, TicketUpdateRequest request) {
        Ticket ticket = findOwnTicket(tenantId, id);
        ticket.setPriority(request.priority());
        return TicketResponse.from(ticketRepository.save(ticket));
    }

    private Ticket findOwnTicket(Long tenantId, Long id) {
        return ticketRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found: " + id));
    }
}
