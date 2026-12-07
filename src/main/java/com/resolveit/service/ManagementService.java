package com.resolveit.service;

import com.resolveit.dto.*;
import com.resolveit.entity.*;
import com.resolveit.enums.*;
import com.resolveit.exception.ApiException;
import com.resolveit.repository.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ManagementService {
    private final AccountService accounts;
    private final UserAccountRepository users;
    private final CategoryRepository categories;
    private final TicketRepository tickets;
    private final TicketActivityRepository activity;
    private final FeedbackRepository feedback;
    private final NotificationRepository notifications;
    private final TicketService workflow;

    public ManagementService(AccountService accounts, UserAccountRepository users, CategoryRepository categories,
        TicketRepository tickets, TicketActivityRepository activity, FeedbackRepository feedback,
        NotificationRepository notifications, TicketService workflow) {
        this.accounts = accounts;
        this.users = users;
        this.categories = categories;
        this.tickets = tickets;
        this.activity = activity;
        this.feedback = feedback;
        this.notifications = notifications;
        this.workflow = workflow;
    }

    @Transactional(readOnly = true)
    public List<Views.CategoryView> categories(boolean includeInactive) {
        return categories.findAll(org.springframework.data.domain.Sort.by("name")).stream()
            .filter(category -> includeInactive || category.getActive()).map(Views.CategoryView::from).toList();
    }

    public Views.CategoryView category(Long id, Requests.CategoryInput input) {
        Category category = id == null ? new Category() : findCategory(id);
        if (id == null) {
            category.setActive(true);
            category.setCreatedAt(Instant.now());
        }
        category.setName(input.name().trim());
        category.setDescription(input.description());
        return Views.CategoryView.from(categories.saveAndFlush(category));
    }

    public Views.CategoryView activateCategory(long id, boolean active) {
        var category = findCategory(id);
        category.setActive(active);
        return Views.CategoryView.from(category);
    }

    private Category findCategory(long id) {
        return categories.findById(id).orElseThrow(() -> ApiException.missing("Category"));
    }

    @Transactional(readOnly = true)
    public List<Views.Notice> inbox(String email) {
        return notifications.findTop100ByUserIdOrderByIdDesc(accounts.current(email).getId()).stream()
            .map(n -> new Views.Notice(n.getId(), n.getTicket().getId(), n.getMessage(), n.getIsRead(), n.getCreatedAt())).toList();
    }

    public void markRead(String email, Long id) {
        Long userId = accounts.current(email).getId();
        if (id == null) notifications.markAllRead(userId);
        else notifications.findByIdAndUserId(id,userId).orElseThrow(() -> ApiException.missing("Notification")).setIsRead(true);
    }

    public record Workload(String engineer, long active) {}
    public record FeedbackRow(Long ticketId, String ticketNumber, int rating, String message) {}
    public record Dashboard(Map<String,Number> metrics, Map<String,Long> statuses, Map<String,Long> priorities,
                            Map<String,Long> categories, Map<String,Long> monthly, List<Views.TicketView> recent,
                            List<Views.TicketView> upcoming, List<Views.Notice> notifications,
                            List<Workload> workload, List<Views.Activity> activity) {}

    @Transactional(readOnly = true)
    public Dashboard dashboard(String email) {
        var actor = accounts.current(email);
        List<Ticket> scoped = switch(actor.getRole()) {
            case ADMIN -> tickets.findAll();
            case EMPLOYEE -> tickets.findByEmployeeId(actor.getId());
            case ENGINEER -> tickets.findByEngineerId(actor.getId());
        };
        var statuses = scoped.stream().collect(Collectors.groupingBy(t -> t.getStatus().name(), TreeMap::new, Collectors.counting()));
        var priorities = scoped.stream().collect(Collectors.groupingBy(t -> t.getPriority().name(), TreeMap::new, Collectors.counting()));
        var byCategory = scoped.stream().collect(Collectors.groupingBy(Ticket::getCategoryName, TreeMap::new, Collectors.counting()));
        var monthly = scoped.stream().collect(Collectors.groupingBy(
            t -> YearMonth.from(t.getCreatedAt().atZone(ZoneOffset.UTC)).toString(), TreeMap::new, Collectors.counting()));
        Instant now = Instant.now();
        Map<String,Number> metrics = new LinkedHashMap<>();
        metrics.put(actor.getRole() == Role.ENGINEER ? "Total assigned" : "Total tickets", scoped.size());
        if (actor.getRole() != Role.ENGINEER) metrics.put("Open", statuses.getOrDefault("OPEN",0L));
        metrics.put("In progress", statuses.getOrDefault("IN_PROGRESS",0L));
        metrics.put("Resolved", statuses.getOrDefault("RESOLVED",0L));
        metrics.put("Closed", statuses.getOrDefault("CLOSED",0L));
        List<Workload> workload = List.of();
        List<Views.Activity> recentActivity = List.of();
        if (actor.getRole() != Role.EMPLOYEE) {
            metrics.put("Overdue", scoped.stream().filter(t -> unfinished(t) && t.getSlaDeadline().isBefore(now)).count());
            metrics.put("Average resolution hours", scoped.stream().filter(t -> t.getResolvedAt() != null)
                .mapToDouble(t -> Duration.between(t.getCreatedAt(), t.getResolvedAt()).toMinutes() / 60.0)
                .average().orElse(0));
        }
        if (actor.getRole() == Role.ENGINEER) {
            metrics.put("Pending", scoped.stream().filter(t -> unfinished(t) && t.getStatus() != Status.IN_PROGRESS).count());
            metrics.put("Average rating", feedback.findByTicketEngineerId(actor.getId()).stream().mapToInt(Feedback::getRating).average().orElse(0));
        }
        if (actor.getRole() == Role.ADMIN) {
            metrics.put("Employees", users.countByRole(Role.EMPLOYEE));
            metrics.put("Engineers", users.countByRole(Role.ENGINEER));
            metrics.put("SLA compliance %", scoped.stream().filter(t -> t.getResolvedAt() != null)
                .mapToInt(t -> t.getResolvedAt().isAfter(t.getSlaDeadline()) ? 0 : 100).average().orElse(0));
            var counts = workflow.workloads();
            workload = users.findByRoleAndActiveTrue(Role.ENGINEER).stream()
                .map(u -> new Workload(u.getFullName(), counts.getOrDefault(u.getId(),0L))).toList();
            recentActivity = activity.findTop10ByOrderByIdDesc().stream().map(TicketService::activityView).toList();
        }
        var recent = scoped.stream().sorted(Comparator.comparing(Ticket::getCreatedAt).reversed()).limit(6)
            .map(Views.TicketView::from).toList();
        var upcoming = scoped.stream().filter(ManagementService::unfinished)
            .sorted(Comparator.comparing(Ticket::getSlaDeadline)).limit(6).map(Views.TicketView::from).toList();
        return new Dashboard(metrics,statuses,priorities,byCategory,monthly,recent,upcoming,inbox(email).stream().limit(5).toList(),
            workload,recentActivity);
    }

    @Transactional(readOnly = true)
    public org.springframework.data.web.PagedModel<FeedbackRow> feedback(int page) {
        return new org.springframework.data.web.PagedModel<>(feedback.findAll(org.springframework.data.domain.PageRequest.of(
            Math.max(page,0), 20, org.springframework.data.domain.Sort.by("id").descending()))
            .map(f -> new FeedbackRow(f.getTicket().getId(),f.getTicket().getTicketNumber(),f.getRating(),f.getMessage())));
    }

    @Transactional(readOnly = true)
    public String csv() {
        var out = new StringBuilder("Ticket,Title,Category,Priority,Status,Engineer,Created,SLA deadline,Resolved\r\n");
        tickets.findAll(org.springframework.data.domain.Sort.by("id")).forEach(t -> out.append(String.join(",",
            cell(t.getTicketNumber()),cell(t.getTitle()),cell(t.getCategoryName()),cell(t.getPriority()),cell(t.getStatus()),
            cell(t.getEngineer() == null ? null : t.getEngineer().getFullName()),cell(t.getCreatedAt()),
            cell(t.getSlaDeadline()),cell(t.getResolvedAt()))).append("\r\n"));
        return out.toString();
    }

    private String cell(Object value) {
        if (value == null) return "\"\"";
        String text = value.toString();
        if (text.matches("(?s)^[\\s]*[=+@-].*") || text.startsWith("\t") || text.startsWith("\r")) text = "'" + text;
        return "\"" + text.replace("\"","\"\"") + "\"";
    }

    private static boolean unfinished(Ticket ticket) {
        return ticket.getStatus() != Status.CLOSED && ticket.getStatus() != Status.RESOLVED;
    }
}
