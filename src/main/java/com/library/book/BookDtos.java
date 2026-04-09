package com.library.book;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;

/**
 * Data Transfer Objects for the Book resource.
 * Groups request and response records in a single namespace to keep the package clean.
 */
public final class BookDtos {

    /** Utility class; not instantiable. */
    private BookDtos() {}

    /**
     * Request payload for creating a new book.
     * All fields except {@code availabilityStatus} are required; availability defaults to
     * {@link AvailabilityStatus#AVAILABLE} when omitted.
     */
    public record CreateBookRequest(
            @NotBlank(message = "Title is required")
            @Size(max = 500, message = "Title must not exceed 500 characters")
            String title,

            @NotBlank(message = "Author is required")
            @Size(max = 255, message = "Author must not exceed 255 characters")
            String author,

            @NotBlank(message = "ISBN is required")
            @Pattern(regexp = "^(?:ISBN(?:-1[03])?:? )?(?=[0-9X]{10}$|(?=(?:[0-9]+[- ]){3})[- 0-9X]{13}$|97[89][0-9]{10}$|(?=(?:[0-9]+[- ]){4})[- 0-9]{17}$).*",
                     message = "ISBN format is invalid")
            String isbn,

            @NotNull(message = "Published year is required")
            @Min(value = 1000, message = "Published year must be a valid year")
            @Max(value = 9999, message = "Published year must be a valid year")
            Integer publishedYear,

            AvailabilityStatus availabilityStatus
    ) {}

    /**
     * Request payload for a partial book update (HTTP PATCH).
     * Any field left {@code null} is ignored and the existing value is preserved.
     */
    public record UpdateBookRequest(
            @Size(max = 500)
            String title,

            @Size(max = 255)
            String author,

            @Pattern(regexp = "^(?:ISBN(?:-1[03])?:? )?(?=[0-9X]{10}$|(?=(?:[0-9]+[- ]){3})[- 0-9X]{13}$|97[89][0-9]{10}$|(?=(?:[0-9]+[- ]){4})[- 0-9]{17}$).*",
                     message = "ISBN format is invalid")
            String isbn,

            @Min(value = 1000) @Max(value = 9999)
            Integer publishedYear,

            AvailabilityStatus availabilityStatus
    ) {}

    /**
     * Outbound representation of a book returned to API clients.
     * Null fields are excluded from JSON serialization.
     */
    @Value
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BookResponse {
        Long id;
        String title;
        String author;
        String isbn;
        Integer publishedYear;
        AvailabilityStatus availabilityStatus;
        Instant createdAt;
        Instant updatedAt;
    }
}
