package com.ua.bookshop.web.dto;

import java.math.BigDecimal;

/** Повні деталі книги. */
public record BookDetailDto(Long id, String title, Long authorId, String authorName,
                            String authorCountry, BigDecimal price, int year, String genre,
                            String coverUrl, String description) {
}
