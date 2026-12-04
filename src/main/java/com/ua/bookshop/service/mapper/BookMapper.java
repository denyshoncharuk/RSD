package com.ua.bookshop.service.mapper;

import com.ua.bookshop.domain.Author;
import com.ua.bookshop.domain.Book;
import com.ua.bookshop.web.dto.BookCardDto;
import com.ua.bookshop.web.dto.BookDetailDto;
import com.ua.bookshop.web.dto.BookRequest;
import org.springframework.stereotype.Component;

@Component
public class BookMapper {

    public BookCardDto toCard(Book b) {
        return new BookCardDto(b.getId(), b.getTitle(), b.getAuthor().getName(),
                b.getPrice(), b.getGenre(), b.getCoverUrl());
    }

    public BookDetailDto toDetail(Book b) {
        Author a = b.getAuthor();
        return new BookDetailDto(b.getId(), b.getTitle(), a.getId(), a.getName(), a.getCountry(),
                b.getPrice(), b.getYear(), b.getGenre(), b.getCoverUrl(), b.getDescription());
    }

    /** id не встановлюється; автора підставляє сервіс (завантажений за authorId). */
    public Book toDomain(BookRequest r, Author author) {
        return new Book(r.title(), author, r.price(), r.year(), r.genre(), r.coverUrl(), r.description());
    }
}
