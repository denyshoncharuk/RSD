package com.ua.bookshop.service;

import com.ua.bookshop.domain.Author;
import com.ua.bookshop.domain.Book;
import com.ua.bookshop.exception.BookNotFoundException;
import com.ua.bookshop.repository.AuthorRepository;
import com.ua.bookshop.repository.BookRepository;
import com.ua.bookshop.service.mapper.BookMapper;
import com.ua.bookshop.web.dto.BookRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BookServiceImplTest {

    BookRepository repository = mock(BookRepository.class);
    AuthorRepository authors = mock(AuthorRepository.class);
    BookServiceImpl service;
    Author author = new Author("Автор", "UA");
    Book book = new Book("Назва", author, new BigDecimal("10"), 2000, "Жанр", null, "опис");

    @BeforeEach
    void setUp() {
        service = new BookServiceImpl(repository, authors, new BookMapper());
    }

    @Test
    void findById_missing_throwsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(BookNotFoundException.class);
    }

    @Test
    void findPage_mapsPageMetadata() {
        when(repository.findPage(null, null, PageRequest.of(1, 1)))
                .thenReturn(new PageImpl<>(List.of(book), PageRequest.of(1, 1), 3));
        var page = service.findPage(" ", null, PageRequest.of(1, 1));
        assertThat(page.content()).hasSize(1);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.totalElements()).isEqualTo(3);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void search_blankQuery_returnsEmptyWithoutHittingRepository() {
        assertThat(service.search("  ")).isEmpty();
        verifyNoInteractions(repository);
    }

    @Test
    void update_missing_throwsNotFound_andDoesNotSave() {
        when(repository.findById(5L)).thenReturn(Optional.empty());
        var req = new BookRequest("T", 1L, BigDecimal.ONE, 2000, "G", null, null);
        assertThatThrownBy(() -> service.update(5L, req)).isInstanceOf(BookNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void delete_missing_throwsNotFound() {
        when(repository.deleteById(7L)).thenReturn(false);
        assertThatThrownBy(() -> service.delete(7L)).isInstanceOf(BookNotFoundException.class);
    }
}
