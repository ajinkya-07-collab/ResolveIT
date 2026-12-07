package com.resolveit.service;

import com.resolveit.dto.*;
import com.resolveit.entity.*;
import com.resolveit.enums.*;
import com.resolveit.exception.ApiException;
import com.resolveit.repository.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TicketService {
    private final TicketRepository tickets;
    private final CategoryRepository categories;
    private final AccountService accounts;
    private final TicketCommentRepository comments;
    private final TicketActivityRepository activity;
    private final FeedbackRepository feedback;
    private final NotificationRepository notifications;
    private final UserAccountRepository users;

    public TicketService(TicketRepository tickets, CategoryRepository categories, AccountService accounts,
                         TicketCommentRepository comments, TicketActivityRepository activity, FeedbackRepository feedback,
                         NotificationRepository notifications, UserAccountRepository users) {
        this.tickets = tickets;
        this.categories = categories;
        this.accounts = accounts;
        this.comments = comments;
        this.activity = activity;
        this.feedback = feedback;
        this.notifications = notifications;
        this.users = users;
    }

    public static Instant deadline(Instant start, Priority priority) {
        return start.plus(switch(priority) {
            case CRITICAL -> 4;
            case HIGH -> 8;
            case MEDIUM -> 24;
            case LOW -> 48;
        }, ChronoUnit.HOURS);
    }

    @Transactional(readOnly = true)
    public Page<Views.TicketView> list(String email, String search, Status status, Priority priority, Long categoryId,
                                      int page, int size, String sort) {
        var actor = accounts.current(email);
        Specification<Ticket> scope = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (actor.getRole() == Role.EMPLOYEE) predicates.add(cb.equal(root.get("employee"), actor));
            if (actor.getRole() == Role.ENGINEER) predicates.add(cb.equal(root.get("engineer"), actor));
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (priority != null) predicates.add(cb.equal(root.get("priority"), priority));
            if (categoryId != null) predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("title")), pattern),
                    cb.like(cb.lower(root.get("ticketNumber")), pattern)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Sort order = switch (sort) {
            case "oldest" -> Sort.by("createdAt", "id");
            case "deadline" -> Sort.by("slaDeadline", "id");
            default -> Sort.by(Sort.Direction.DESC, "createdAt", "id");
        };
        return tickets.findAll(scope, PageRequest.of(Math.max(page,0), Math.clamp(size,1,100), order))
            .map(Views.TicketView::from);
    }

    public Ticket access(UserAccount actor, long id) {
        var ticket = tickets.findById(id).orElseThrow(() -> ApiException.missing("Ticket"));
        boolean allowed = switch (actor.getRole()) {
            case ADMIN -> true;
            case EMPLOYEE -> actor.getId().equals(ticket.getEmployee().getId());
            case ENGINEER -> ticket.getEngineer() != null && actor.getId().equals(ticket.getEngineer().getId());
        };
        if (!allowed) throw ApiException.forbidden();
        return ticket;
    }

    @Transactional(readOnly = true)
    public Views.TicketView details(String email, long id) {
        return Views.TicketView.from(access(accounts.current(email), id));
    }

    public Views.TicketView create(String email, Requests.CreateTicket request) {
        var employee = requireRole(email, Role.EMPLOYEE);
        var category = categories.findById(request.categoryId()).filter(Category::getActive)
            .orElseThrow(() -> ApiException.invalid("Choose an active category."));
        var ticket = new Ticket();
        Instant now = Instant.now();
        ticket.setTitle(request.title().trim());
        ticket.setDescription(request.description().trim());
        ticket.setCategory(category);
        ticket.setCategoryName(category.getName());
        ticket.setEmployee(employee);
        ticket.setStatus(Status.OPEN);
        ticket.setPriority(request.priority());
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        ticket.setSlaDeadline(deadline(now, request.priority()));
        tickets.saveAndFlush(ticket);
        ticket.setTicketNumber(String.format(Locale.ROOT, "TKT-%d-%06d", now.atZone(ZoneOffset.UTC).getYear(), ticket.getId()));
        log(ticket, employee, "CREATED", null, "OPEN", "Ticket submitted");
        return Views.TicketView.from(ticket);
    }

    public Views.TicketView assign(String email, long id, long engineerId) {
        var actor = requireRole(email, Role.ADMIN);
        var ticket = access(actor, id);
        ensureActive(ticket);
        var engineer = accounts.byId(engineerId);
        if (engineer.getRole() != Role.ENGINEER || !engineer.getActive()) {
            throw ApiException.invalid("Select an active support engineer.");
        }
        var previous = ticket.getEngineer();
        Status previousStatus = ticket.getStatus();
        if (previous != null && previous.getId().equals(engineerId) && previousStatus != Status.REOPENED) {
            return Views.TicketView.from(ticket);
        }
        ticket.setEngineer(engineer);
        ticket.setAssignedAt(Instant.now());
        if (previousStatus == Status.OPEN || previousStatus == Status.REOPENED) ticket.setStatus(Status.ASSIGNED);
        log(ticket, actor, previous == null ? "ASSIGNED" : "REASSIGNED",
            previous == null ? null : previous.getFullName(), engineer.getFullName(), "Engineer assignment updated");
        if (previousStatus != ticket.getStatus()) {
            log(ticket, actor, "STATUS_UPDATED", previousStatus.name(), ticket.getStatus().name(), null);
        }
        notifyParticipants(ticket, actor, "Assigned to " + engineer.getFullName());
        return Views.TicketView.from(ticket);
    }

    public Views.TicketView prioritize(String email, long id, Priority priority) {
        var actor = requireRole(email, Role.ADMIN);
        var ticket = access(actor,id);
        ensureActive(ticket);
        if (ticket.getPriority() != priority) {
            var previous = ticket.getPriority();
            ticket.setPriority(priority);
            ticket.setSlaDeadline(deadline(ticket.getCreatedAt(), priority));
            log(ticket, actor, "PRIORITY_CHANGED", previous.name(), priority.name(), null);
            notifyParticipants(ticket, actor, "Ticket priority changed to " + priority);
        }
        return Views.TicketView.from(ticket);
    }

    public static boolean canEngineerMove(Status from, Status to) {
        return switch (from) {
            case ASSIGNED, ON_HOLD, REOPENED -> to == Status.IN_PROGRESS;
            case IN_PROGRESS -> to == Status.ON_HOLD || to == Status.RESOLVED;
            default -> false;
        };
    }

    public Views.TicketView move(String email, long id, Requests.Move request) {
        var actor = requireRole(email, Role.ENGINEER);
        var ticket = access(actor,id);
        Status status = request.status();
        if (!canEngineerMove(ticket.getStatus(),status)) throw ApiException.invalid("That status transition is unavailable.");
        if (status == Status.RESOLVED) {
            if (request.notes() == null || request.notes().isBlank()) throw ApiException.invalid("Enter resolution notes.");
            ticket.setResolutionNotes(request.notes().trim());
            ticket.setResolvedAt(Instant.now());
        }
        transition(ticket, actor, status, status == Status.RESOLVED ? "RESOLVED" : "STATUS_UPDATED", request.notes());
        return Views.TicketView.from(ticket);
    }

    public Views.TicketView closeOrReopen(String email, long id, boolean close, String reason) {
        var actor = requireRole(email, Role.EMPLOYEE);
        var ticket = access(actor,id);
        if (ticket.getStatus() != Status.RESOLVED) throw ApiException.invalid("Only resolved tickets can be closed or reopened.");
        if (close) {
            ticket.setClosedAt(Instant.now());
            transition(ticket, actor, Status.CLOSED, "CLOSED", null);
        } else {
            if (reason == null || reason.isBlank()) throw ApiException.invalid("Enter a reopening reason.");
            ticket.setResolvedAt(null);
            ticket.setResolutionNotes(null);
            transition(ticket, actor, Status.REOPENED, "REOPENED", reason.trim());
        }
        return Views.TicketView.from(ticket);
    }

    public Views.Comment comment(String email, long id, String text) {
        var actor = accounts.current(email);
        var ticket = access(actor,id);
        if (ticket.getStatus() == Status.CLOSED) throw ApiException.invalid("Closed tickets are read-only.");
        var comment = new TicketComment();
        comment.setTicket(ticket);
        comment.setUser(actor);
        comment.setComment(text.trim());
        comment.setCreatedAt(Instant.now());
        comments.save(comment);
        log(ticket, actor, "COMMENT_ADDED", null, null, null);
        notifyParticipants(ticket, actor, "New comment on " + ticket.getTicketNumber());
        return commentView(comment);
    }

    @Transactional(readOnly = true)
    public List<Views.Comment> comments(String email, long id) {
        access(accounts.current(email),id);
        return comments.findByTicketIdOrderByIdAsc(id).stream().map(this::commentView).toList();
    }

    @Transactional(readOnly = true)
    public List<Views.Activity> history(String email, long id) {
        access(accounts.current(email),id);
        return activity.findByTicketIdOrderByIdAsc(id).stream().map(TicketService::activityView).toList();
    }

    public Views.Rating rate(String email, long id, Requests.Rate request) {
        var actor = requireRole(email, Role.EMPLOYEE);
        var ticket = access(actor,id);
        if (ticket.getStatus() != Status.CLOSED) throw ApiException.invalid("Close the ticket before leaving feedback.");
        if (feedback.findByTicketId(id).isPresent()) throw ApiException.conflict("Feedback was already submitted.");
        var rating = new Feedback();
        rating.setEmployee(actor);
        rating.setTicket(ticket);
        rating.setRating(request.rating());
        rating.setMessage(request.message());
        rating.setCreatedAt(Instant.now());
        return ratingView(feedback.saveAndFlush(rating));
    }

    @Transactional(readOnly = true)
    public Optional<Views.Rating> rating(String email, long id) {
        access(accounts.current(email),id);
        return feedback.findByTicketId(id).map(TicketService::ratingView);
    }

    @Transactional(readOnly = true)
    public Optional<Views.Account> suggest(String email, long id) {
        var ticket = access(requireRole(email, Role.ADMIN),id);
        var workloads = workloads();
        return users.findByRoleAndActiveTrue(Role.ENGINEER).stream().filter(UserAccount::getAvailable)
            .min(Comparator.<UserAccount,Boolean>comparing(user -> !matches(user,ticket))
                .thenComparingLong(user -> workloads.getOrDefault(user.getId(),0L))
                .thenComparing(UserAccount::getId))
            .map(Views.Account::from);
    }

    Map<Long,Long> workloads() {
        return tickets.activeWorkloads(List.of(Status.RESOLVED, Status.CLOSED)).stream()
            .collect(java.util.stream.Collectors.toMap(TicketRepository.Workload::getEngineerId, TicketRepository.Workload::getTotal));
    }

    private boolean matches(UserAccount user, Ticket ticket) {
        String specialization = user.getSpecialization();
        return specialization != null && !specialization.isBlank()
            && ticket.getCategoryName().toLowerCase(Locale.ROOT).contains(specialization.trim().toLowerCase(Locale.ROOT));
    }

    private void transition(Ticket ticket, UserAccount actor, Status status, String action, String notes) {
        var previous = ticket.getStatus();
        ticket.setStatus(status);
        log(ticket, actor, action, previous.name(), status.name(), notes);
        notifyParticipants(ticket, actor, "Ticket status changed to " + status.name().replace('_',' '));
    }

    private void log(Ticket ticket, UserAccount actor, String action, String oldValue, String newValue, String description) {
        var event = new TicketActivity();
        event.setTicket(ticket);
        event.setPerformedBy(actor);
        event.setAction(action);
        event.setOldValue(oldValue);
        event.setNewValue(newValue);
        event.setDescription(description);
        event.setCreatedAt(Instant.now());
        ticket.setUpdatedAt(event.getCreatedAt());
        activity.save(event);
    }

    private void notifyParticipants(Ticket ticket, UserAccount actor, String message) {
        notify(ticket, ticket.getEmployee(), actor, message);
        notify(ticket, ticket.getEngineer(), actor, message);
        if (ticket.getStatus() == Status.REOPENED) {
            users.findByRoleAndActiveTrue(Role.ADMIN).forEach(admin -> notify(ticket, admin, actor, message));
        }
    }

    private void notify(Ticket ticket, UserAccount recipient, UserAccount actor, String message) {
        if (recipient == null || !recipient.getActive() || recipient.getId().equals(actor.getId())) return;
        var notice = new Notification();
        notice.setUser(recipient);
        notice.setTicket(ticket);
        notice.setMessage(message);
        notice.setCreatedAt(Instant.now());
        notifications.save(notice);
    }

    private UserAccount requireRole(String email, Role role) {
        var actor = accounts.current(email);
        if (actor.getRole() != role) throw ApiException.forbidden();
        return actor;
    }

    private void ensureActive(Ticket ticket) {
        if (ticket.getStatus() == Status.CLOSED || ticket.getStatus() == Status.RESOLVED) {
            throw ApiException.invalid("Only active tickets can be updated.");
        }
    }

    private Views.Comment commentView(TicketComment comment) {
        return new Views.Comment(comment.getUser().getFullName(), comment.getComment(), comment.getCreatedAt());
    }

    static Views.Activity activityView(TicketActivity event) {
        return new Views.Activity(event.getTicket().getId(), event.getPerformedBy().getFullName(), event.getAction(),
            event.getOldValue(), event.getNewValue(), event.getDescription(), event.getCreatedAt());
    }

    static Views.Rating ratingView(Feedback rating) {
        return new Views.Rating(rating.getRating(), rating.getMessage(), rating.getCreatedAt());
    }
}
