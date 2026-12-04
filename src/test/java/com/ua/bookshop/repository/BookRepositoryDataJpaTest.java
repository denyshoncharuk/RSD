package com.ua.bookshop.repository;

import com.ua.bookshop.domain.Author;
import com.ua.bookshop.domain.Book;
import com.ua.bookshop.repository.jpa.BookJpaRepository;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тести шару репозиторію проти РЕАЛЬНОГО PostgreSQL (Testcontainers).
 * Кожен тест відкочується (@DataJpaTest), сам готує дані з унікальними словами
 * і перевіряє лише їх — не залежить від сидів Liquibase й не припускає id.
 */
@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class BookRepositoryDataJpaTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired BookJpaRepository repository;
    @Autowired TestEntityManager em;

    private Author author(String name) {
        return em.persist(new Author(name, "Тестландія"));
    }

    private Book book(String title, Author a, String genre, String description) {
        return em.persist(new Book(title, a, new BigDecimal("100.00"), 2000, genre, null, description));
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    @Test
    void page_returnsRequestedSize_andTotals() {
        long before = repository.count();
        Author a = author("Автор пагінації");
        for (int i = 0; i < 25; i++) {
            book("Книга пагінації " + i, a, "ЖанрПагінації", "опис");
        }
        flushAndClear();

        Page<Book> page = repository.findAll(PageRequest.of(0, 10, Sort.by("id")));

        assertThat(page.getContent()).hasSize(10);
        assertThat(page.getTotalElements()).isEqualTo(before + 25);
        assertThat(page.getTotalPages()).isEqualTo((int) Math.ceil((before + 25) / 10.0));
    }

    @Test
    void page_sortsByPriceDescending() {
        Author a = author("Автор сортування");
        em.persist(new Book("Дешева сортувальна", a, new BigDecimal("1.00"), 2000, "ЖанрСорт", null, "x"));
        em.persist(new Book("Дорога сортувальна", a, new BigDecimal("999999.00"), 2000, "ЖанрСорт", null, "x"));
        flushAndClear();

        Page<Book> page = repository.findAll(PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "price")));

        assertThat(page.getContent().get(0).getTitle()).isEqualTo("Дорога сортувальна");
    }

    @Test
    void search_findsByWord_notBySubstring() {
        Author a = author("Автор пошуку");
        book("Квантограф", a, "ЖанрПошук", "Книга про квантовий світ");
        flushAndClear();

        // ціле слово (з опису) — знаходить
        assertThat(repository.searchFullText("квантовий")).extracting(Book::getTitle).contains("Квантограф");
        // підрядок слова — НЕ знаходить (на відміну від LIKE)
        assertThat(repository.searchFullText("квант")).extracting(Book::getTitle).doesNotContain("Квантограф");
    }

    @Test
    void search_multipleWords_narrowTheResult() {
        Author a = author("Автор вузького пошуку");
        book("Зюйдвест", a, "ЖанрПошук", "альфаслово бетаслово");
        book("Нордвест", a, "ЖанрПошук", "альфаслово");
        flushAndClear();

        assertThat(repository.searchFullText("альфаслово")).extracting(Book::getTitle)
                .contains("Зюйдвест", "Нордвест");
        assertThat(repository.searchFullText("альфаслово бетаслово")).extracting(Book::getTitle)
                .containsExactly("Зюйдвест");
    }

    @Test
    void search_ranksMoreRelevantFirst() {
        Author a = author("Автор релевантності");
        // слово в назві (вага A) має бути вище, ніж лише в описі (вага B)
        book("Опис без слова", a, "ЖанрРанг", "тут згадано рангослово лише в описі");
        book("Рангослово у назві", a, "ЖанрРанг", "нейтральний опис");
        flushAndClear();

        List<Book> found = repository.searchFullText("рангослово");

        assertThat(found).extracting(Book::getTitle)
                .containsExactly("Рангослово у назві", "Опис без слова");
    }

    @Test
    void search_triggerKeepsVectorInSyncOnUpdate() {
        Author a = author("Автор тригера");
        Book b = book("Тригерна", a, "ЖанрТригер", "старе тригерслово");
        flushAndClear();
        assertThat(repository.searchFullText("тригерслово")).hasSize(1);

        Book managed = repository.findById(b.getId()).orElseThrow();
        managed.setDescription("нове описовеслово");
        flushAndClear();

        assertThat(repository.searchFullText("тригерслово")).isEmpty();
        assertThat(repository.searchFullText("описовеслово")).hasSize(1);
    }

    @Test
    void filter_byGenreAndAuthor_withOptionalParams() {
        Author a1 = author("Фільтрувальник Перший");
        Author a2 = author("Фільтрувальник Другий");
        book("Ф1", a1, "ЖанрФільтр", "x");
        book("Ф2", a2, "ЖанрФільтр", "x");
        book("Ф3", a2, "ІнийЖанрФільтр", "x");
        flushAndClear();
        PageRequest p = PageRequest.of(0, 50);

        assertThat(repository.filter("жанрфільтр", null, p).getContent())
                .extracting(Book::getTitle).containsExactlyInAnyOrder("Ф1", "Ф2");
        assertThat(repository.filter(null, "%другий%", p).getContent())
                .extracting(Book::getTitle).containsExactlyInAnyOrder("Ф2", "Ф3");
        assertThat(repository.filter("жанрфільтр", "%другий%", p).getContent())
                .extracting(Book::getTitle).containsExactly("Ф2");
        assertThat(repository.findByAuthorNameContainingIgnoreCase("ПЕРШИЙ", p).getContent())
                .extracting(Book::getTitle).contains("Ф1");
        assertThat(repository.findByGenreIgnoreCase("ЖАНРФІЛЬТР")).hasSize(2);
    }

    @Test
    void nPlusOne_withoutGraph_vs_withEntityGraph() {
        Author a1 = author("Автор N1");
        Author a2 = author("Автор N2");
        Author a3 = author("Автор N3");
        for (Author a : List.of(a1, a2, a3)) {
            book("N+1 книга " + a.getName(), a, "ЖанрN1", "x");
        }
        flushAndClear();
        Statistics stats = em.getEntityManager().getEntityManagerFactory()
                .unwrap(SessionFactory.class).getStatistics();
        PageRequest p = PageRequest.of(0, 3, Sort.by(Sort.Direction.DESC, "id"));

        // БЕЗ графа: 1 запит по books + по одному на кожного автора (3 різні) = 4 SELECT
        stats.clear();
        repository.findAllWithoutGraph(p).getContent().forEach(b -> b.getAuthor().getName());
        long lazyAuthorLoads = stats.getEntityLoadCount();
        long withoutGraphQueries = stats.getPrepareStatementCount();
        assertThat(withoutGraphQueries).isGreaterThanOrEqualTo(1 + 3 /* + count */);

        em.clear();

        // З @EntityGraph: один SELECT з JOIN (+ count для Page) — кількість не залежить від N
        stats.clear();
        repository.findAll(p).getContent().forEach(b -> b.getAuthor().getName());
        long withGraphQueries = stats.getPrepareStatementCount();

        assertThat(withGraphQueries).isLessThanOrEqualTo(2); // select + count
        assertThat(withGraphQueries).isLessThan(withoutGraphQueries);
        assertThat(lazyAuthorLoads).isPositive();
    }
}
