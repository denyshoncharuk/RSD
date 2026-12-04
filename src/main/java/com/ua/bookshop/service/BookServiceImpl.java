package com.ua.bookshop.service;

import com.ua.bookshop.domain.Author;
import com.ua.bookshop.domain.Book;
import com.ua.bookshop.exception.AuthorNotFoundException;
import com.ua.bookshop.exception.BookNotFoundException;
import com.ua.bookshop.repository.AuthorRepository;
import com.ua.bookshop.repository.BookRepository;
import com.ua.bookshop.service.mapper.BookMapper;
import com.ua.bookshop.web.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @Transactional на класі: мапінг у DTO (читає LAZY-автора) відбувається в межах транзакції,
 * тож merge() у update() не дає LazyInitializationException (open-in-view вимкнено).
 */
@Service
@Transactional
public class BookServiceImpl implements BookService {

    private final BookRepository repository;
    private final AuthorRepository authors;
    private final BookMapper mapper;

    public BookServiceImpl(BookRepository repository, AuthorRepository authors, BookMapper mapper) {
        this.repository = repository;
        this.authors = authors;
        this.mapper = mapper;
    }

    @Override
    public List<BookCardDto> findAll(String genre) {
        List<Book> books = blank(genre) ? repository.findAll() : repository.findByGenre(genre.trim());
        return books.stream().map(mapper::toCard).toList();
    }

    @Override
    public PageDto<BookCardDto> findPage(String genre, String author, Pageable pageable) {
        Page<Book> page = repository.findPage(
                blank(genre) ? null : genre.trim(),
                blank(author) ? null : author.trim(),
                pageable);
        return new PageDto<>(page.getContent().stream().map(mapper::toCard).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    @Override
    public List<BookCardDto> search(String q) {
        if (blank(q)) {
            return List.of();
        }
        return repository.searchFullText(q.trim()).stream().map(mapper::toCard).toList();
    }

    @Override
    public BookDetailDto findById(Long id) {
        return repository.findById(id).map(mapper::toDetail).orElseThrow(() -> new BookNotFoundException(id));
    }

    @Override
    public BookDetailDto create(BookRequest request) {
        Book saved = repository.save(mapper.toDomain(request, author(request.authorId())));
        return mapper.toDetail(saved);
    }

    @Override
    public BookDetailDto update(Long id, BookRequest request) {
        if (repository.findById(id).isEmpty()) {
            throw new BookNotFoundException(id);
        }
        Book book = mapper.toDomain(request, author(request.authorId()));
        book.setId(id);
        return mapper.toDetail(repository.save(book));
    }

    @Override
    public void delete(Long id) {
        if (!repository.deleteById(id)) {
            throw new BookNotFoundException(id);
        }
    }

    private Author author(Long authorId) {
        return authors.findById(authorId).orElseThrow(() -> new AuthorNotFoundException(authorId));
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
