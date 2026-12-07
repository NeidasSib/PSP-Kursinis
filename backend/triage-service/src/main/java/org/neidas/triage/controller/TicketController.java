package org.neidas.triage.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.TicketResponse;
import org.neidas.triage.dto.TicketUpdateRequest;
import org.neidas.triage.security.CurrentUser;
import org.neidas.triage.service.TicketService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

/** Tickets of the caller's organisation. The tenant always comes from the caller's token, never from the request. */
@RestController
@RequestMapping("/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    /** {@code GET /tickets}: one page of the organisation's tickets. */
    @GetMapping
    public Page<TicketResponse> getTickets(CurrentUser user, Pageable pageable) {
        return ticketService.getTickets(user.tenantId(), pageable);
    }

    /** {@code GET /tickets/{id}}: the ticket, or 404 if it is not in the caller's organisation. */
    @GetMapping("/{id}")
    public TicketResponse getTicket(CurrentUser user, @PathVariable Long id) {
        return ticketService.getTicket(user.tenantId(), id);
    }

    /** {@code PATCH /tickets/{id}}: changes the priority, or 404 if the ticket is not in the caller's organisation. */
    @PatchMapping("/{id}")
    public TicketResponse updateTicket(CurrentUser user, @PathVariable Long id,
                                       @RequestBody @Valid TicketUpdateRequest request) {
        return ticketService.updateTicket(user.tenantId(), id, request);
    }
}
