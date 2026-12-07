package com.resolveit.dto;

import com.resolveit.entity.*;
import com.resolveit.enums.*;
import java.time.Instant;

public final class Views {
    private Views() {}

    public record Account(Long id, String fullName, String email, Role role, String department,
                          String phone, String specialization, boolean active, boolean available) {
        public static Account from(UserAccount user) {
            return new Account(user.getId(), user.getFullName(), user.getEmail(), user.getRole(),
                user.getDepartment(), user.getPhone(), user.getSpecialization(), user.getActive(), user.getAvailable());
        }
    }

    public record CategoryView(Long id, String name, String description, boolean active) {
        public static CategoryView from(Category item) {
            return new CategoryView(item.getId(), item.getName(), item.getDescription(), item.getActive());
        }
    }

    public record TicketView(Long id, String ticketNumber, String title, String description, Long categoryId,
                             String category, Priority priority, Status status, String employee, Long engineerId,
                             String engineer, String resolutionNotes, Instant createdAt, Instant updatedAt,
                             Instant assignedAt, Instant resolvedAt, Instant closedAt, Instant slaDeadline) {
        public static TicketView from(Ticket t) {
            UserAccount engineer = t.getEngineer();
            return new TicketView(t.getId(), t.getTicketNumber(), t.getTitle(), t.getDescription(),
                t.getCategory().getId(), t.getCategoryName(), t.getPriority(), t.getStatus(), t.getEmployee().getFullName(),
                engineer == null ? null : engineer.getId(), engineer == null ? null : engineer.getFullName(),
                t.getResolutionNotes(), t.getCreatedAt(), t.getUpdatedAt(), t.getAssignedAt(), t.getResolvedAt(),
                t.getClosedAt(), t.getSlaDeadline());
        }
    }

    public record Comment(String author, String comment, Instant createdAt) {}
    public record Activity(Long ticketId, String actor, String action, String oldValue, String newValue,
                           String description, Instant createdAt) {}
    public record Rating(int rating, String message, Instant createdAt) {}
    public record Notice(Long id, Long ticketId, String message, boolean read, Instant createdAt) {}
}
