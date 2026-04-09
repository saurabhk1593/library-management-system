package com.library.book;

import com.library.book.BookDtos.*;
import com.library.common.exception.DuplicateResourceException;
import com.library.common.exception.ResourceNotFoundException;
import com.library.common.response.PagedResponse;
import com.library.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;

/**
 * Service layer for book management operations.
 * All methods are read-only by default; write operations override the transaction to allow mutations.
 * When a book transitions from BORROWED to AVAILABLE, an async notification is dispatched to
 * all users who have wishlisted the book.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)         // Default read-only; write methods override
public class BookService {

    private final BookRepository bookRepository;
    private final BookMapper bookMapper;
    private final NotificationService notificationService;

    // ---- CRUD ----

    /**
     * Persists a new book and returns its representation.
     *
     * @param request the validated creation payload
     * @return the saved book as a {@link BookResponse}
     * @throws IllegalArgumentException   if {@code publishedYear} is in the future
     * @throws DuplicateResourceException if a book with the same ISBN already exists
     */
    @Transactional
    public BookResponse createBook(CreateBookRequest request) {
        validatePublishedYear(request.publishedYear());
        Book book = bookMapper.toEntity(request);
        try {
            Book saved = bookRepository.save(book);
            log.info("Book created: id={} isbn={}", saved.getId(), saved.getIsbn());
            return bookMapper.toResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateResourceException("A book with ISBN '" + request.isbn() + "' already exists");
        }
    }

    /**
     * Returns a paginated list of books, optionally filtered by author and/or published year.
     * Results are sorted by creation date descending (newest first).
     *
     * @param author        optional author name filter (case-insensitive partial match)
     * @param publishedYear optional published year filter
     * @param page          zero-based page index
     * @param size          number of items per page
     * @return paginated book responses
     */
    public PagedResponse<BookResponse> listBooks(String author, Integer publishedYear,
                                                  int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<BookResponse> result = bookRepository
                .findAllWithFilters(author, publishedYear, pageable)
                .map(bookMapper::toResponse);
        return PagedResponse.from(result);
    }

    /**
     * Retrieves a single non-deleted book by its id.
     *
     * @param id the book's primary key
     * @return the book as a {@link BookResponse}
     * @throws ResourceNotFoundException if no active book exists with the given id
     */
    public BookResponse getBook(Long id) {
        return bookMapper.toResponse(findActiveBook(id));
    }

    /**
     * Partially updates an existing book. Only non-null fields in the request are applied.
     * If the update transitions the book from BORROWED to AVAILABLE, an async notification
     * is sent to all users who have wishlisted it.
     *
     * @param id      the id of the book to update
     * @param request the partial update payload
     * @return the updated book as a {@link BookResponse}
     * @throws ResourceNotFoundException  if no active book exists with the given id
     * @throws IllegalArgumentException   if {@code publishedYear} is in the future
     * @throws DuplicateResourceException if the new ISBN conflicts with another book
     */
    @Transactional
    public BookResponse updateBook(Long id, UpdateBookRequest request) {
        if (request.publishedYear() != null) {
            validatePublishedYear(request.publishedYear());
        }
        Book book = findActiveBook(id);

        // Capture pre-update status to detect BORROWED → AVAILABLE transition
        boolean triggerNotification = request.availabilityStatus() != null
                && book.isBecomingAvailable(request.availabilityStatus());

        bookMapper.updateEntityFromRequest(request, book);

        try {
            Book updated = bookRepository.save(book);
            log.info("Book updated: id={} status={}", updated.getId(), updated.getAvailabilityStatus());

            if (triggerNotification) {
                notificationService.notifyWishlistedUsers(updated.getId(), updated.getTitle());
            }

            return bookMapper.toResponse(updated);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateResourceException("A book with ISBN '" + request.isbn() + "' already exists");
        }
    }

    /**
     * Soft-deletes a book by marking it as deleted without removing its database row.
     * Uses a targeted UPDATE query to avoid loading the entity.
     *
     * @param id the id of the book to delete
     * @throws ResourceNotFoundException if no active book exists with the given id
     */
    @Transactional
    public void deleteBook(Long id) {
        // Soft delete via targeted UPDATE — avoids loading the full entity
        int affected = bookRepository.softDeleteById(id);
        if (affected == 0) {
            throw new ResourceNotFoundException("Book not found with id: " + id);
        }
        log.info("Book soft-deleted: id={}", id);
    }

    /**
     * Performs a full-text search over book titles and authors using MySQL MATCH/AGAINST.
     * Results are sorted alphabetically by title.
     *
     * @param query the search query string; must not be blank
     * @param page  zero-based page index
     * @param size  number of items per page
     * @return paginated book responses matching the query
     * @throws IllegalArgumentException if {@code query} is null or blank
     */
    public PagedResponse<BookResponse> searchBooks(String query, int page, int size) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Search query must not be blank");
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by("title").ascending());
        Page<BookResponse> result = bookRepository
                .searchByTitleOrAuthor(query.trim(), pageable)
                .map(bookMapper::toResponse);
        return PagedResponse.from(result);
    }

    // ---- Helpers ----

    /**
     * Loads a non-deleted book or throws {@link ResourceNotFoundException}.
     *
     * @param id the book's primary key
     * @return the active {@link Book} entity
     */
    private Book findActiveBook(Long id) {
        return bookRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id: " + id));
    }

    /**
     * Ensures the given published year is not in the future.
     *
     * @param publishedYear the year to validate
     * @throws IllegalArgumentException if the year exceeds the current year
     */
    private void validatePublishedYear(Integer publishedYear) {
        int currentYear = Year.now().getValue();
        if (publishedYear > currentYear) {
            throw new IllegalArgumentException(
                    "Published year cannot be in the future. Current year is " + currentYear);
        }
    }
}
