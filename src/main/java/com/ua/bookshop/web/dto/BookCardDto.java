package com.ua.bookshop.web.dto;

import java.math.BigDecimal;

/** Картка книги для переліку. */
public record BookCardDto(Long id, String title, String authorName, BigDecimal price,
                          String genre, String coverUrl) {
}
