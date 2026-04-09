package com.library.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when an attempt is made to create a resource that already exists (e.g., duplicate ISBN).
 * Maps to HTTP 409 Conflict via {@link org.springframework.web.bind.annotation.ResponseStatus}.
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class DuplicateResourceException extends RuntimeException {

    /**
     * @param message human-readable description of the conflicting resource
     */
    public DuplicateResourceException(String message) {
        super(message);
    }
}
