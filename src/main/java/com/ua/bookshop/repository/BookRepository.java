package com.ua.bookshop.repository;

import com.ua.bookshop.domain.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/** Доменний контракт сховища книг (сервіс залежить від нього, а не від JPA). */
public interface BookRepository {
    List<Book> findAll();
    List<Book> findByGenre(String genre);
    Page<Book> findPage(String genre, String author, Pageable pageable);
    List<Book> searchFullText(String q);
    Optional<Book> findById(Long id);
    Book save(Book book);
    boolean deleteById(Long id);
}
