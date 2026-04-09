package com.library.book;

import com.library.common.audit.Auditable;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;


/**
 * JPA entity representing a book in the library catalogue.
 * Implements soft-delete: records are never physically removed; instead the
 * {@code deleted} flag is set to {@code true} and a {@code deletedAt} timestamp is recorded.
 * The {@code @SQLRestriction} annotation transparently excludes deleted rows from all queries.
 */
@Entity
@Table(name = "books")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@org.hibernate.annotations.SQLRestriction("deleted = 0")   // Transparent soft-delete filter
public class Book extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(nullable = false, length = 255)
    private String author;

    @Column(nullable = false, unique = true, length = 20)
    private String isbn;

    @Column(name = "published_year", nullable = false)
    private Short publishedYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "availability_status", nullable = false, length = 20)
    private AvailabilityStatus availabilityStatus;

    @Column(nullable = false)
    private boolean deleted = false;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    /**
     * Marks this book as deleted without removing its database row.
     * Sets {@code deleted=true} and records the deletion timestamp.
     */
    public void softDelete() {
        this.deleted = true;
        this.deletedAt = Instant.now();
    }

    /**
     * Returns {@code true} when a status update would transition this book
     * from {@link AvailabilityStatus#BORROWED} to {@link AvailabilityStatus#AVAILABLE},
     * which triggers wishlist notifications.
     *
     * @param newStatus the incoming availability status from the update request
     * @return {@code true} if the book is currently BORROWED and {@code newStatus} is AVAILABLE
     */
    public boolean isBecomingAvailable(AvailabilityStatus newStatus) {
        return this.availabilityStatus == AvailabilityStatus.BORROWED
                && newStatus == AvailabilityStatus.AVAILABLE;
    }
}
