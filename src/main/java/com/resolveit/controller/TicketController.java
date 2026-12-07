package com.resolveit.controller;

import com.resolveit.dto.*;
import com.resolveit.enums.*;
import com.resolveit.service.TicketService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.data.web.PagedModel;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class TicketController {
    private final TicketService tickets;
    public TicketController(TicketService tickets) { this.tickets = tickets; }

    @GetMapping({"/tickets/my", "/tickets/assigned", "/admin/tickets"})
    PagedModel<Views.TicketView> list(Principal actor, @RequestParam(required=false) String search,
        @RequestParam(required=false) Status status, @RequestParam(required=false) Priority priority,
        @RequestParam(required=false) Long categoryId, @RequestParam(defaultValue="0") int page,
        @RequestParam(defaultValue="20") int size, @RequestParam(defaultValue="newest") String sort) {
        return new PagedModel<>(tickets.list(actor.getName(), search, status, priority, categoryId, page, size, sort));
    }

    @PostMapping("/tickets") @ResponseStatus(HttpStatus.CREATED)
    Views.TicketView create(Principal actor, @Valid @RequestBody Requests.CreateTicket request) {
        return tickets.create(actor.getName(), request);
    }

    @GetMapping("/tickets/{id}")
    Views.TicketView details(Principal actor, @PathVariable long id) { return tickets.details(actor.getName(),id); }

    @PatchMapping("/tickets/{id}/status")
    Views.TicketView status(Principal actor, @PathVariable long id, @Valid @RequestBody Requests.Move request) {
        return tickets.move(actor.getName(),id,request);
    }

    @PatchMapping("/tickets/{id}/close")
    Views.TicketView close(Principal actor, @PathVariable long id) {
        return tickets.closeOrReopen(actor.getName(),id,true,null);
    }

    @PatchMapping("/tickets/{id}/reopen")
    Views.TicketView reopen(Principal actor, @PathVariable long id, @Valid @RequestBody Requests.Text request) {
        return tickets.closeOrReopen(actor.getName(),id,false,request.text());
    }

    @GetMapping("/tickets/{id}/comments")
    List<Views.Comment> comments(Principal actor, @PathVariable long id) { return tickets.comments(actor.getName(),id); }

    @PostMapping("/tickets/{id}/comments") @ResponseStatus(HttpStatus.CREATED)
    Views.Comment comment(Principal actor, @PathVariable long id, @Valid @RequestBody Requests.Text request) {
        return tickets.comment(actor.getName(),id,request.text());
    }

    @GetMapping("/tickets/{id}/activity")
    List<Views.Activity> activity(Principal actor, @PathVariable long id) { return tickets.history(actor.getName(),id); }

    @PostMapping("/tickets/{id}/feedback") @ResponseStatus(HttpStatus.CREATED)
    Views.Rating rate(Principal actor, @PathVariable long id, @Valid @RequestBody Requests.Rate request) {
        return tickets.rate(actor.getName(),id,request);
    }

    @GetMapping("/tickets/{id}/feedback")
    ResponseEntity<Views.Rating> rating(Principal actor, @PathVariable long id) {
        return tickets.rating(actor.getName(),id).map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PatchMapping("/admin/tickets/{id}/assign")
    Views.TicketView assign(Principal actor, @PathVariable long id, @Valid @RequestBody Requests.Assignment request) {
        return tickets.assign(actor.getName(),id,request.engineerId());
    }

    @PatchMapping("/admin/tickets/{id}/priority")
    Views.TicketView priority(Principal actor, @PathVariable long id, @Valid @RequestBody Requests.Prioritize request) {
        return tickets.prioritize(actor.getName(),id,request.priority());
    }

    @GetMapping("/admin/tickets/{id}/suggested-engineer")
    ResponseEntity<Views.Account> suggest(Principal actor, @PathVariable long id) {
        return tickets.suggest(actor.getName(),id).map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
