package com.ua.bookshop.web;

import com.ua.bookshop.exception.BookNotFoundException;
import com.ua.bookshop.service.BookService;
import com.ua.bookshop.web.dto.BookCardDto;
import com.ua.bookshop.web.dto.PageDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BookController.class)
class BookControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean BookService service;

    @Test
    void get_missing_returns404() throws Exception {
        when(service.findById(999L)).thenThrow(new BookNotFoundException(999L));
        mvc.perform(get("/api/books/999")).andExpect(status().isNotFound());
    }

    @Test
    void page_bindsPageableParams() throws Exception {
        var card = new BookCardDto(1L, "T", "A", BigDecimal.TEN, "G", null);
        when(service.findPage(any(), any(), any())).thenReturn(new PageDto<>(List.of(card), 1, 5, 11, 3));
        mvc.perform(get("/api/books/page?page=1&size=5&sort=price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.content[0].title").value("T"));
    }

    @Test
    void search_isRoutedBeforeIdPath() throws Exception {
        when(service.search("слово")).thenReturn(List.of());
        mvc.perform(get("/api/books/search").param("q", "слово")).andExpect(status().isOk());
    }

    @Test
    void post_invalidBody_returns400() throws Exception {
        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"authorId\":1,\"price\":-1,\"year\":2000,\"genre\":\"G\"}"))
                .andExpect(status().isBadRequest());
    }
}
