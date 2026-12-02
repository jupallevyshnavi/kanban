package com.kanban.web;

import jakarta.validation.constraints.*;

import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(@Email @NotBlank String email, @NotBlank String name, @Size(min = 6) String password) {}
    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}
    public record AuthResponse(String token, String name, String email) {}

    public record TitleRequest(@NotBlank @Size(max = 200) String title) {}
    public record CardUpdateRequest(@NotBlank @Size(max = 200) String title, @Size(max = 2000) String description) {}
    public record MoveRequest(@NotNull Long listId, double position) {}
    public record MemberRequest(@Email @NotBlank String email) {}

    public record CardDto(Long id, String title, String description, double position) {}
    public record ListDto(Long id, String title, double position, List<CardDto> cards) {}
    public record BoardDto(Long id, String name, List<String> members, List<ListDto> lists) {}
    public record BoardSummary(Long id, String name) {}
}
