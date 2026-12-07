package org.neidas.triage.service;

import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.TicketResponse;
import org.neidas.triage.dto.TicketUpdateRequest;
import org.neidas.triage.model.Ticket;
import org.neidas.triage.repository.TicketRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tickets of one tenant. Another tenant's ticket is "not found", exactly like a ticket that does not exist. */
@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;

    /**
     * @param tenantId the caller's tenant
     * @param pageable page, size and sort order
     * @return one page of the tenant's tickets
     */
    public Page<TicketResponse> getTickets(Long tenantId, Pageable pageable) {
        return ticketRepository.findAllByTenantId(tenantId, pageable).map(TicketResponse::from);
    }

    /**
     * @param tenantId the caller's tenant
     * @param id       ticket ID
     * @return the ticket
     * @throws NotFoundException if there is no such ticket in this tenant
     */
    public TicketResponse getTicket(Long tenantId, Long id) {
        return TicketResponse.from(findOwnTicket(tenantId, id));
    }

    /**
     * Changes the priority of one of the tenant's tickets.
     *
     * @param tenantId the caller's tenant
     * @param id       ticket ID
     * @param request  the new priority
     * @return the changed ticket
     * @throws NotFoundException if there is no such ticket in this tenant
     */
    @Transactional
    public TicketResponse updateTicket(Long tenantId, Long id, TicketUpdateRequest request) {
        Ticket ticket = findOwnTicket(tenantId, id);
        ticket.setPriority(request.priority());
        return TicketResponse.from(ticketRepository.save(ticket));
    }

    private Ticket findOwnTicket(Long tenantId, Long id) {
        return ticketRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new NotFoundException("Ticket not found: " + id));
    }
}
