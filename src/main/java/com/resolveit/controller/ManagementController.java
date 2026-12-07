package com.resolveit.controller;

import com.resolveit.dto.*;
import com.resolveit.enums.Role;
import com.resolveit.service.*;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.data.web.PagedModel;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ManagementController {
    private final ManagementService management;
    private final AccountService accounts;

    public ManagementController(ManagementService management, AccountService accounts) {
        this.management = management;
        this.accounts = accounts;
    }

    @GetMapping("/categories")
    List<Views.CategoryView> categories() { return management.categories(false); }

    @GetMapping("/admin/categories")
    List<Views.CategoryView> adminCategories() { return management.categories(true); }

    @PostMapping("/admin/categories") @ResponseStatus(HttpStatus.CREATED)
    Views.CategoryView createCategory(@Valid @RequestBody Requests.CategoryInput input) {
        return management.category(null,input);
    }

    @PutMapping("/admin/categories/{id}")
    Views.CategoryView editCategory(@PathVariable long id, @Valid @RequestBody Requests.CategoryInput input) {
        return management.category(id,input);
    }

    @PatchMapping("/admin/categories/{id}/status")
    Views.CategoryView categoryStatus(@PathVariable long id, @Valid @RequestBody Requests.Activation input) {
        return management.activateCategory(id,input.active());
    }

    @GetMapping("/admin/users")
    PagedModel<Views.Account> users(@RequestParam(required=false) Role role, @RequestParam(required=false) String search,
        @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return new PagedModel<>(accounts.list(role,search,page,size));
    }

    @PostMapping("/admin/engineers") @ResponseStatus(HttpStatus.CREATED)
    Views.Account engineer(@Valid @RequestBody Requests.Account input) { return accounts.create(input,Role.ENGINEER); }

    @PutMapping("/admin/engineers/{id}")
    Views.Account editEngineer(@PathVariable long id, @Valid @RequestBody Requests.Profile input) {
        return accounts.editEngineer(id,input);
    }

    @PatchMapping("/admin/users/{id}/status")
    Views.Account userStatus(Principal actor, @PathVariable long id, @Valid @RequestBody Requests.Activation input) {
        return accounts.activate(actor.getName(),id,input.active());
    }

    @GetMapping({"/dashboard/employee","/dashboard/engineer","/dashboard/admin","/admin/reports"})
    ManagementService.Dashboard dashboard(Principal actor) { return management.dashboard(actor.getName()); }

    @GetMapping("/admin/feedback")
    PagedModel<ManagementService.FeedbackRow> feedback(@RequestParam(defaultValue="0") int page) {
        return management.feedback(page);
    }

    @GetMapping("/admin/reports/export")
    ResponseEntity<String> export() {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
            .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=resolveit-tickets.csv").body(management.csv());
    }

    @GetMapping("/notifications")
    List<Views.Notice> notifications(Principal actor) { return management.inbox(actor.getName()); }

    @PatchMapping("/notifications/{id}/read") @ResponseStatus(HttpStatus.NO_CONTENT)
    void read(Principal actor, @PathVariable long id) { management.markRead(actor.getName(),id); }

    @PatchMapping("/notifications/read-all") @ResponseStatus(HttpStatus.NO_CONTENT)
    void readAll(Principal actor) { management.markRead(actor.getName(),null); }
}
