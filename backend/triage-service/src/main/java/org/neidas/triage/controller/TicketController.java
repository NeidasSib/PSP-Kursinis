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

/** The tenant always comes from the caller's token (CurrentUser), never from the request. */
@RestController
@RequestMapping("/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @GetMapping
    public Page<TicketResponse> getTickets(CurrentUser user, Pageable pageable) {
        return ticketService.getTickets(user.tenantId(), pageable);
    }

    @GetMapping("/{id}")
    public TicketResponse getTicket(CurrentUser user, @PathVariable Long id) {
        return ticketService.getTicket(user.tenantId(), id);
    }

    @PatchMapping("/{id}")
    public TicketResponse updateTicket(CurrentUser user, @PathVariable Long id,
                                       @RequestBody @Valid TicketUpdateRequest request) {
        return ticketService.updateTicket(user.tenantId(), id, request);
    }
}
