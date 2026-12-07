package com.resolveit.dto;

import com.resolveit.enums.*;
import jakarta.validation.constraints.*;

public final class Requests {
    private Requests() {}

    public record Account(@NotBlank @Size(max=120) String fullName,
                          @NotBlank @Email @Size(max=254) String email,
                          @NotBlank @Size(min=10,max=72) String password,
                          @Size(max=120) String department,
                          @Size(max=120) String specialization) {}
    public record Profile(@NotBlank @Size(max=120) String fullName, @Size(max=120) String department,
                          @Size(max=32) String phone, @Size(max=120) String specialization, Boolean available) {}
    public record Password(@NotBlank @Size(max=72) String currentPassword,
                           @NotBlank @Size(min=10,max=72) String newPassword) {}
    public record CreateTicket(@NotBlank @Size(max=160) String title, @NotBlank @Size(max=4000) String description,
                               @NotNull Long categoryId, @NotNull Priority priority) {}
    public record Move(@NotNull Status status, @Size(max=4000) String notes) {}
    public record Text(@NotBlank @Size(max=4000) String text) {}
    public record Assignment(@NotNull Long engineerId) {}
    public record Prioritize(@NotNull Priority priority) {}
    public record Activation(@NotNull Boolean active) {}
    public record CategoryInput(@NotBlank @Size(max=120) String name, @Size(max=500) String description) {}
    public record Rate(@NotNull @Min(1) @Max(5) Integer rating, @Size(max=2000) String message) {}
}
