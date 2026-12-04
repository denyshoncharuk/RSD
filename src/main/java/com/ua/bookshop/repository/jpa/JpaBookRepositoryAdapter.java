package com.ua.bookshop.repository.jpa;

import com.ua.bookshop.domain.Book;
import com.ua.bookshop.repository.BookRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Адаптер: доменний {@link BookRepository} поверх Spring Data JPA. */
@Repository
public class JpaBookRepositoryAdapter implements BookRepository {

    private final BookJpaRepository jpa;

    public JpaBookRepositoryAdapter(BookJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Book> findAll() {
        return jpa.findAll();
    }

    @Override
    public List<Book> findByGenre(String genre) {
        return jpa.findByGenreIgnoreCase(genre);
    }

    @Override
    public Page<Book> findPage(String genre, String author, Pageable pageable) {
        if (genre == null && author == null) {
            return jpa.findAll(pageable);
        }
        return jpa.filter(
                genre == null ? null : genre.toLowerCase(),
                author == null ? null : "%" + author.toLowerCase() + "%",
                pageable);
    }

    @Override
    public List<Book> searchFullText(String q) {
        List<Book> ranked = jpa.searchFullText(q);
        if (ranked.isEmpty()) {
            return ranked;
        }
        // Нативний запит не вміє EntityGraph → автори були б LAZY (N+1 у маппері).
        // Довантажуємо їх одним запитом і повертаємо у порядку релевантності.
        List<Long> ids = ranked.stream().map(Book::getId).toList();
        Map<Long, Book> byId = jpa.findByIdIn(ids).stream()
                .collect(Collectors.toMap(Book::getId, Function.identity()));
        return ids.stream().map(byId::get).toList();
    }

    @Override
    public Optional<Book> findById(Long id) {
        return jpa.findById(id);
    }

    @Override
    public Book save(Book book) {
        return jpa.save(book);
    }

    @Override
    public boolean deleteById(Long id) {
        if (jpa.existsById(id)) {
            jpa.deleteById(id);
            return true;
        }
        return false;
    }
}
