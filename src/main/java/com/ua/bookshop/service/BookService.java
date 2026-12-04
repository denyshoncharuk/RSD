package com.ua.bookshop.service;

import com.ua.bookshop.web.dto.*;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface BookService {
    List<BookCardDto> findAll(String genre);
    PageDto<BookCardDto> findPage(String genre, String author, Pageable pageable);
    List<BookCardDto> search(String q);
    BookDetailDto findById(Long id);
    BookDetailDto create(BookRequest request);
    BookDetailDto update(Long id, BookRequest request);
    void delete(Long id);
}
