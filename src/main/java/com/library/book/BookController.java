package com.library.book;

import com.library.book.BookDtos.*;
import com.library.common.response.ApiResponse;
import com.library.common.response.PagedResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller exposing CRUD and search endpoints for the Book resource.
 * Base path: {@code /api/v1/books}
 */
@Validated
@RestController
@RequestMapping("/api/v1/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    /**
     * Creates a new book entry in the catalogue.
     *
     * @param request the validated book creation payload
     * @return 201 Created with the persisted book
     */
    @PostMapping
    public ResponseEntity<ApiResponse<BookResponse>> createBook(
            @Valid @RequestBody CreateBookRequest request) {

        BookResponse response = bookService.createBook(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(response));
    }

    /**
     * Returns a paginated list of books with optional filtering by author and/or published year.
     *
     * @param author        optional author name filter
     * @param publishedYear optional published year filter
     * @param page          zero-based page number (default 0)
     * @param size          page size between 1 and 100 (default 20)
     * @return 200 OK with paginated book list
     */
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<BookResponse>>> listBooks(
            @RequestParam(required = false) String author,
            @RequestParam(required = false) Integer publishedYear,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        PagedResponse<BookResponse> result = bookService.listBooks(author, publishedYear, page, size);
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    /**
     * Retrieves a single book by its id.
     *
     * @param id the book's primary key
     * @return 200 OK with the book, or 404 if not found
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BookResponse>> getBook(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(bookService.getBook(id)));
    }

    /**
     * Partially updates an existing book. Only provided (non-null) fields are applied.
     *
     * @param id      the id of the book to update
     * @param request the validated partial update payload
     * @return 200 OK with the updated book, or 404 if not found
     */
    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse<BookResponse>> updateBook(
            @PathVariable Long id,
            @Valid @RequestBody UpdateBookRequest request) {

        return ResponseEntity.ok(ApiResponse.ok(bookService.updateBook(id, request)));
    }

    /**
     * Soft-deletes a book (marks it as deleted without removing the database row).
     *
     * @param id the id of the book to delete
     * @return 204 No Content on success, or 404 if not found
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable Long id) {
        bookService.deleteBook(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Full-text search over book titles and authors.
     *
     * @param query the search query string
     * @param page  zero-based page number (default 0)
     * @param size  page size between 1 and 100 (default 20)
     * @return 200 OK with paginated search results
     */
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<PagedResponse<BookResponse>>> searchBooks(
            @RequestParam String query,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        PagedResponse<BookResponse> result = bookService.searchBooks(query, page, size);
        return ResponseEntity.ok(ApiResponse.ok(result));
    }
}
