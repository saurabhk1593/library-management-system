package com.library.book;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Book} entities.
 * The {@code @SQLRestriction("deleted = 0")} on {@link Book} transparently filters
 * soft-deleted rows from all JPQL queries; native queries include the condition explicitly.
 */
@Repository
public interface BookRepository extends JpaRepository<Book, Long> {

    /**
     * Checks whether a book with the given ISBN already exists (used during creation).
     *
     * @param isbn the ISBN to look up
     * @return {@code true} if any non-deleted book has this ISBN
     */
    boolean existsByIsbn(String isbn);

    /**
     * Checks for a duplicate ISBN, excluding the book with the specified id (used during update).
     *
     * @param isbn the ISBN to look up
     * @param id   the id of the book being updated, which should be excluded from the check
     * @return {@code true} if another book already uses this ISBN
     */
    boolean existsByIsbnAndIdNot(String isbn, Long id);

    /**
     * Retrieves a non-deleted book by its id.
     *
     * @param id the book's primary key
     * @return an {@link Optional} containing the book, or empty if not found or soft-deleted
     */
    Optional<Book> findByIdAndDeletedFalse(Long id);

    /**
     * Returns a paginated list of books filtered by optional author and published-year criteria.
     * Both filters support {@code null} values, which are treated as "no filter".
     *
     * @param author        optional partial author name (case-insensitive contains match)
     * @param publishedYear optional exact published year
     * @param pageable      pagination and sort parameters
     * @return page of matching books
     */
    @Query("""
        SELECT b FROM Book b
        WHERE (:author IS NULL OR LOWER(b.author) LIKE LOWER(CONCAT('%', :author, '%')))
          AND (:publishedYear IS NULL OR b.publishedYear = :publishedYear)
        """)
    Page<Book> findAllWithFilters(
            @Param("author") String author,
            @Param("publishedYear") Integer publishedYear,
            Pageable pageable);

    /**
     * Full-text search across the {@code title} and {@code author} columns using MySQL
     * {@code MATCH … AGAINST} in boolean mode. Excludes soft-deleted rows.
     *
     * @param query    the boolean-mode search expression
     * @param pageable pagination and sort parameters
     * @return page of matching books ranked by relevance
     */
    @Query(value = "SELECT * FROM books WHERE MATCH(title, author) AGAINST(:query IN BOOLEAN MODE) AND deleted = 0",
            countQuery = "SELECT COUNT(*) FROM books WHERE MATCH(title, author) AGAINST(:query IN BOOLEAN MODE) AND deleted = 0",
            nativeQuery = true)
    Page<Book> searchByTitleOrAuthor(@Param("query") String query, Pageable pageable);

    /**
     * Soft-deletes a book by setting {@code deleted=true} and recording the deletion timestamp,
     * without loading the entity into memory.
     *
     * @param id the id of the book to delete
     * @return number of rows updated (0 means no book with that id existed)
     */
    @Modifying
    @Query("UPDATE Book b SET b.deleted = true, b.deletedAt = CURRENT_TIMESTAMP WHERE b.id = :id")
    int softDeleteById(@Param("id") Long id);
}
