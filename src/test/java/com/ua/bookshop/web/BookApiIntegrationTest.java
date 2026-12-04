package com.ua.bookshop.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Наскрізний CRUD + пошук: весь застосунок проти реального PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class BookApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;

    static final String BODY = """
            {"title":"%s","authorId":%d,"price":150.50,"year":2024,"genre":"ІнтеграційнийЖанр","description":"%s"}""";

    @Test
    void crud_fullCycle() throws Exception {
        // POST → 201
        String created = mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.formatted("Інтеграційна", 1, "унікальнеінтслово")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorName").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String id = created.replaceAll(".*\"id\":(\\d+).*", "$1");

        // пошук знаходить нову книгу (тригер оновив search_vector)
        mvc.perform(get("/api/books/search").param("q", "унікальнеінтслово"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("Інтеграційна"));

        // PUT зі зміною автора → 200 (регресія: LazyInitializationException після merge)
        mvc.perform(put("/api/books/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.formatted("Інтеграційна 2", 2, "унікальнеінтслово")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Інтеграційна 2"))
                .andExpect(jsonPath("$.authorId").value(2));

        // фільтр за жанром (список і сторінка)
        mvc.perform(get("/api/books").param("genre", "інтеграційнийжанр"))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/books/page").param("genre", "ІнтеграційнийЖанр").param("size", "5"))
                .andExpect(jsonPath("$.totalElements").value(1));

        // DELETE → 204, далі 404
        mvc.perform(delete("/api/books/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/books/" + id)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/books/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void create_withUnknownAuthor_returns404() throws Exception {
        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.formatted("X", 99999, "y")))
                .andExpect(status().isNotFound());
    }

    @Test
    void page_twoDifferentPages_andSeedLoadedByLiquibase() throws Exception {
        mvc.perform(get("/api/books/page").param("page", "0").param("size", "5").param("sort", "id"))
                .andExpect(jsonPath("$.content", hasSize(5)))
                .andExpect(jsonPath("$.content[0].id").value(1));
        mvc.perform(get("/api/books/page").param("page", "1").param("size", "5").param("sort", "id"))
                .andExpect(jsonPath("$.content[0].id").value(6));
    }
}
