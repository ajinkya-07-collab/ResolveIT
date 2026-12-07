package com.resolveit.service;

import com.resolveit.dto.*;
import com.resolveit.entity.UserAccount;
import com.resolveit.enums.Role;
import com.resolveit.exception.ApiException;
import com.resolveit.repository.UserAccountRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import org.springframework.data.domain.*;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AccountService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwords;
    private final SessionRegistry sessions;

    public AccountService(UserAccountRepository users, PasswordEncoder passwords, SessionRegistry sessions) {
        this.users = users;
        this.passwords = passwords;
        this.sessions = sessions;
    }

    @Transactional(readOnly = true)
    public UserDetails load(String email) {
        var user = users.findByEmail(normalize(email))
            .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        return User.withUsername(user.getEmail()).password(user.getPasswordHash()).roles(user.getRole().name())
            .disabled(!user.getActive()).build();
    }

    public UserAccount current(String email) {
        var user = users.findByEmail(normalize(email)).orElseThrow(ApiException::forbidden);
        if (!user.getActive()) throw ApiException.forbidden();
        return user;
    }

    public UserAccount byId(long id) {
        return users.findById(id).orElseThrow(() -> ApiException.missing("Account"));
    }

    public Views.Account create(Requests.Account request, Role role) {
        String email = normalize(request.email());
        if (users.findByEmail(email).isPresent()) throw ApiException.conflict("An account already uses that email.");
        checkPassword(request.password());
        var user = new UserAccount();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwords.encode(request.password()));
        user.setRole(role);
        user.setActive(true);
        user.setAvailable(role == Role.ENGINEER);
        user.setDepartment(request.department());
        if (role == Role.ENGINEER) user.setSpecialization(request.specialization());
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(user.getCreatedAt());
        return Views.Account.from(users.saveAndFlush(user));
    }

    public Views.Account profile(String email, Requests.Profile request) {
        var user = current(email);
        user.setFullName(request.fullName().trim());
        user.setDepartment(request.department());
        user.setPhone(request.phone());
        if (user.getRole() == Role.ENGINEER) {
            user.setSpecialization(request.specialization());
            if (request.available() != null) user.setAvailable(request.available());
        }
        user.setUpdatedAt(Instant.now());
        return Views.Account.from(user);
    }

    public Views.Account editEngineer(long id, Requests.Profile request) {
        var engineer = byId(id);
        if (engineer.getRole() != Role.ENGINEER) throw ApiException.invalid("Select an engineer account.");
        engineer.setFullName(request.fullName().trim());
        engineer.setDepartment(request.department());
        engineer.setPhone(request.phone());
        engineer.setSpecialization(request.specialization());
        if (request.available() != null) engineer.setAvailable(request.available());
        engineer.setUpdatedAt(Instant.now());
        return Views.Account.from(engineer);
    }

    public void password(String email, Requests.Password request) {
        var user = current(email);
        if (!passwords.matches(request.currentPassword(), user.getPasswordHash())) {
            throw ApiException.invalid("The current password is incorrect.");
        }
        checkPassword(request.newPassword());
        user.setPasswordHash(passwords.encode(request.newPassword()));
        user.setUpdatedAt(Instant.now());
        expire(user.getEmail());
    }

    public Views.Account activate(String email, long id, boolean active) {
        var actor = current(email);
        var user = byId(id);
        if (!active && actor.getId().equals(user.getId())) throw ApiException.invalid("You cannot deactivate your own account.");
        user.setActive(active);
        user.setUpdatedAt(Instant.now());
        if (!active) expire(user.getEmail());
        return Views.Account.from(user);
    }

    @Transactional(readOnly = true)
    public Page<Views.Account> list(Role role, String search, int page, int size) {
        return users.findAll((root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (role != null) predicates.add(cb.equal(root.get("role"), role));
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("fullName")), pattern),
                    cb.like(cb.lower(root.get("email")), pattern)));
            }
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        }, PageRequest.of(Math.max(0,page), Math.clamp(size,1,100), Sort.by("fullName","id"))).map(Views.Account::from);
    }

    private void expire(String email) {
        sessions.getAllPrincipals().stream()
            .filter(principal -> principal instanceof UserDetails details && details.getUsername().equals(email))
            .flatMap(principal -> sessions.getAllSessions(principal, false).stream())
            .forEach(info -> info.expireNow());
    }

    public static String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }

    private void checkPassword(String password) {
        int bytes = password.getBytes(StandardCharsets.UTF_8).length;
        if (password.length() < 10 || bytes > 72 || password.isBlank()) {
            throw ApiException.invalid("Use at least 10 characters and at most 72 UTF-8 bytes for passwords.");
        }
    }
}
