package com.library.book;

/**
 * Represents the current lending state of a {@link Book}.
 */
public enum AvailabilityStatus {
    /** The book is on the shelf and can be borrowed. */
    AVAILABLE,
    /** The book has been lent out and is not currently available. */
    BORROWED
}
