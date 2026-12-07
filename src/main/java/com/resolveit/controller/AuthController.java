package com.resolveit.controller;

import com.resolveit.dto.*;
import com.resolveit.enums.Role;
import com.resolveit.service.AccountService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AccountService accounts;
    public AuthController(AccountService accounts) { this.accounts = accounts; }

    @GetMapping("/auth/csrf") CsrfToken csrf(CsrfToken token) { return token; }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    Views.Account register(@Valid @RequestBody Requests.Account request) {
        return accounts.create(request, Role.EMPLOYEE);
    }

    @GetMapping({"/auth/me", "/profile"})
    Views.Account me(Principal principal) { return Views.Account.from(accounts.current(principal.getName())); }

    @PutMapping("/profile")
    Views.Account profile(Principal principal, @Valid @RequestBody Requests.Profile request) {
        return accounts.profile(principal.getName(),request);
    }

    @PatchMapping("/profile/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void password(Principal principal, @Valid @RequestBody Requests.Password request) {
        accounts.password(principal.getName(), request);
    }
}
