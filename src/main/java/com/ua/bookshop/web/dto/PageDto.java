package com.ua.bookshop.web.dto;

import java.util.List;

/** Вузький контракт сторінки (замість Spring-типу Page<T>). */
public record PageDto<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
}
