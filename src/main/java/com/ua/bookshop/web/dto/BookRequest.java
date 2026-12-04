package com.ua.bookshop.web.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** Вхідний DTO для POST/PUT — без id (його задає сервер). */
public record BookRequest(
        @NotBlank String title,
        @NotNull Long authorId,
        @NotNull @Positive BigDecimal price,
        @Min(1) @Max(2100) int year,
        @NotBlank String genre,
        String coverUrl,
        @Size(max = 2000) String description) {
}
