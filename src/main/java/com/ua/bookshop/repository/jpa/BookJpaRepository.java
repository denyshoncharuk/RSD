package com.ua.bookshop.repository.jpa;

import com.ua.bookshop.domain.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookJpaRepository extends JpaRepository<Book, Long> {

    // ---- N+1 вирішено через @EntityGraph: автор підтягується тим самим запитом (JOIN) ----

    @Override
    @EntityGraph(attributePaths = {"author"})
    Page<Book> findAll(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"author"})
    List<Book> findAll();

    @Override
    @EntityGraph(attributePaths = {"author"})
    Optional<Book> findById(Long id);

    /**
     * ДЕМО N+1: те саме, що findAll(Pageable), але БЕЗ графа — author лишається LAZY-проксі,
     * тож кожне звернення до автора породжує окремий SELECT. Використовується лише в тесті.
     */
    @Query(value = "SELECT b FROM Book b", countQuery = "SELECT count(b) FROM Book b")
    Page<Book> findAllWithoutGraph(Pageable pageable);

    // ---- Фільтр за полем: похідний метод ----

    @EntityGraph(attributePaths = {"author"})
    List<Book> findByGenreIgnoreCase(String genre);

    @EntityGraph(attributePaths = {"author"})
    Page<Book> findByAuthorNameContainingIgnoreCase(String authorName, Pageable pageable);

    /**
     * Фільтр з ОПЦІЙНИМИ параметрами: null → умова не застосовується.
     * Патерни ("%…%", нижній регістр) будує адаптер; у JPQL — LIKE CAST(:p AS string),
     * бо LOWER/CONCAT над nullable-параметром на Postgres ламається (визначення типу параметра).
     */
    @EntityGraph(attributePaths = {"author"})
    @Query(value = """
            SELECT b FROM Book b
            WHERE (:genre IS NULL OR LOWER(b.genre) = CAST(:genre AS string))
              AND (:authorPattern IS NULL OR LOWER(b.author.name) LIKE CAST(:authorPattern AS string))
            """,
            countQuery = """
            SELECT count(b) FROM Book b
            WHERE (:genre IS NULL OR LOWER(b.genre) = CAST(:genre AS string))
              AND (:authorPattern IS NULL OR LOWER(b.author.name) LIKE CAST(:authorPattern AS string))
            """)
    Page<Book> filter(@Param("genre") String genre,
                      @Param("authorPattern") String authorPattern,
                      Pageable pageable);

    // ---- Повнотекстовий пошук (нативний SQL: у JPQL немає @@ / ts_rank) ----

    @Query(value = """
            SELECT * FROM books
            WHERE search_vector @@ plainto_tsquery('simple', :q)
            ORDER BY ts_rank(search_vector, plainto_tsquery('simple', :q)) DESC, id
            """, nativeQuery = true)
    List<Book> searchFullText(@Param("q") String q);

    /** Другий крок пошуку: ті самі книги разом з авторами одним запитом (без N+1). */
    @EntityGraph(attributePaths = {"author"})
    List<Book> findByIdIn(List<Long> ids);
}
