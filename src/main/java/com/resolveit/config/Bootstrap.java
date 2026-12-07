package com.resolveit.config;

import com.resolveit.dto.Requests;
import com.resolveit.enums.*;
import com.resolveit.repository.*;
import com.resolveit.service.*;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

@Configuration
public class Bootstrap {
    @Bean
    @org.springframework.core.annotation.Order(0)
    ApplicationRunner initialAdmin(Environment env, AccountService accounts, UserAccountRepository users) {
        return args -> {
            String email = env.getProperty("ADMIN_EMAIL");
            String password = env.getProperty("ADMIN_PASSWORD");
            if (email == null && password == null) return;
            if (email == null || password == null || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
                throw new IllegalStateException("Supply a valid ADMIN_EMAIL and ADMIN_PASSWORD together.");
            }
            String normalized = AccountService.normalize(email);
            var existing = users.findByEmail(normalized);
            if (existing.isEmpty()) {
                accounts.create(new Requests.Account("ResolveIT Administrator", normalized, password, "IT", null), Role.ADMIN);
            } else if (existing.get().getRole() != Role.ADMIN) {
                throw new IllegalStateException("ADMIN_EMAIL already belongs to a non-administrator.");
            }
        };
    }

    @Bean
    @Profile("demo")
    @org.springframework.core.annotation.Order(1)
    ApplicationRunner sampleData(Environment env, AccountService accounts, TicketService tickets,
                                 CategoryRepository categories, TicketRepository repository) {
        return args -> {
            String password = env.getRequiredProperty("DEMO_PASSWORD");
            String admin = env.getRequiredProperty("ADMIN_EMAIL");
            if (repository.count() != 0) return;
            long[] engineers = new long[3];
            String[] specializations = {"Hardware","Software","Network"};
            for (int i = 0; i < engineers.length; i++) {
                String email = "engineer" + (i + 1) + "@demo.resolveit.example";
                engineers[i] = demoAccount(accounts, "Support Engineer " + (i + 1), email, password,
                    Role.ENGINEER,specializations[i]);
            }
            var items = categories.findAll();
            for (int i = 0; i < 5; i++) {
                String email = "employee" + (i + 1) + "@demo.resolveit.example";
                demoAccount(accounts, "Employee " + (i + 1), email, password, Role.EMPLOYEE,null);
                var category = items.get(i % items.size());
                var ticket = tickets.create(email, new Requests.CreateTicket(category.getName() + " assistance",
                    "Please investigate the issue affecting my workstation.", category.getId(), Priority.values()[i % 4]));
                if (i == 0) continue;
                int index = i % engineers.length;
                String engineer = "engineer" + (index + 1) + "@demo.resolveit.example";
                tickets.assign(admin,ticket.id(),engineers[index]);
                if (i == 1) continue;
                tickets.move(engineer,ticket.id(),new Requests.Move(Status.IN_PROGRESS,null));
                tickets.comment(engineer,ticket.id(),"Investigation is underway.");
                if (i == 2) continue;
                tickets.move(engineer,ticket.id(),new Requests.Move(Status.RESOLVED,"Issue verified and corrected."));
                if (i == 3) continue;
                tickets.closeOrReopen(email,ticket.id(),true,null);
                tickets.rate(email,ticket.id(),new Requests.Rate(5,"The workstation is working again."));
            }
        };
    }

    private long demoAccount(AccountService accounts, String name, String email, String password, Role role, String specialization) {
        return accounts.create(new Requests.Account(name,email,password,"Operations",specialization),role).id();
    }
}
