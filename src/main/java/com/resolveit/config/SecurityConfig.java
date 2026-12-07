package com.resolveit.config;

import com.resolveit.service.AccountService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.*;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwords() { return new BCryptPasswordEncoder(); }
    @Bean SessionRegistry sessions() { return new SessionRegistryImpl(); }
    @Bean HttpSessionEventPublisher sessionEvents() { return new HttpSessionEventPublisher(); }
    @Bean UserDetailsService userDetails(AccountService accounts) { return accounts::load; }

    @Bean
    SecurityFilterChain security(HttpSecurity http, SessionRegistry sessions) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/index.html", "/login.html", "/register.html", "/denied.html", "/error",
                    "/css/**", "/js/**", "/assets/**", "/api/auth/csrf", "/api/auth/login", "/api/auth/register").permitAll()
                .requestMatchers("/api/admin/**", "/api/dashboard/admin", "/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/dashboard/engineer", "/engineer/**", "/api/tickets/assigned").hasRole("ENGINEER")
                .requestMatchers("/api/dashboard/employee", "/employee/**", "/api/tickets/my").hasRole("EMPLOYEE")
                .requestMatchers(HttpMethod.POST, "/api/tickets", "/api/tickets/*/feedback").hasRole("EMPLOYEE")
                .requestMatchers(HttpMethod.PATCH, "/api/tickets/*/close", "/api/tickets/*/reopen").hasRole("EMPLOYEE")
                .requestMatchers(HttpMethod.PATCH, "/api/tickets/*/status").hasRole("ENGINEER")
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login.html").loginProcessingUrl("/api/auth/login")
                .usernameParameter("email")
                .successHandler((req,res,auth) -> res.setStatus(204))
                .failureHandler((req,res,ex) -> json(res, 401, "Invalid email or password, or account inactive.")))
            .logout(logout -> logout.logoutUrl("/api/auth/logout")
                .logoutSuccessHandler((req,res,auth) -> res.setStatus(204)))
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((req,res,ex) -> {
                    if (req.getRequestURI().startsWith("/api/")) json(res,401,"Sign in to continue.");
                    else res.sendRedirect("/login.html");
                })
                .accessDeniedHandler((req,res,ex) -> {
                    if (req.getRequestURI().startsWith("/api/")) json(res,403,"Access denied or security token expired.");
                    else res.sendRedirect("/denied.html");
                }))
            .sessionManagement(session -> session.maximumSessions(-1).sessionRegistry(sessions)
                .expiredSessionStrategy(event -> json(event.getResponse(),401,"Session expired. Sign in again.")));
        return http.build();
    }

    private static void json(HttpServletResponse response, int status, String message) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
