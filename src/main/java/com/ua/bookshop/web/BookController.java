package com.ua.bookshop.web;

import com.ua.bookshop.service.BookService;
import com.ua.bookshop.web.dto.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService service;

    public BookController(BookService service) {
        this.service = service;
    }

    /** GET /api/books?genre=Детектив — перелік (необов'язковий фільтр за жанром). */
    @GetMapping
    public List<BookCardDto> list(@RequestParam(required = false) String genre) {
        return service.findAll(genre);
    }

    /** GET /api/books/page?page=0&size=5&sort=price,desc&genre=..&author=.. */
    @GetMapping("/page")
    public PageDto<BookCardDto> page(@RequestParam(required = false) String genre,
                                     @RequestParam(required = false) String author,
                                     Pageable pageable) {
        return service.findPage(genre, author, pageable);
    }

    /** GET /api/books/search?q=... — оголошено ПЕРЕД /{id}. */
    @GetMapping("/search")
    public List<BookCardDto> search(@RequestParam String q) {
        return service.search(q);
    }

    @GetMapping("/{id}")
    public BookDetailDto get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookDetailDto create(@Valid @RequestBody BookRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public BookDetailDto update(@PathVariable Long id, @Valid @RequestBody BookRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
