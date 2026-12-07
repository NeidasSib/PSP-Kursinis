package org.neidas.triage.controller;

import lombok.RequiredArgsConstructor;
import org.neidas.triage.dto.TicketResponse;
import org.neidas.triage.service.TicketService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @GetMapping
    public Page<TicketResponse> getTickets(@RequestHeader(TenantHeader.NAME) Long tenantId, Pageable pageable) {
        return ticketService.getTickets(tenantId, pageable);
    }

    @GetMapping("/{id}")
    public TicketResponse getTicket(@RequestHeader(TenantHeader.NAME) Long tenantId, @PathVariable Long id) {
        return ticketService.getTicket(tenantId, id);
    }
}
