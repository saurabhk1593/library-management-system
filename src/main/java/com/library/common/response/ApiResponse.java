package com.library.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.time.Instant;

/**
 * Generic wrapper for all REST API responses.
 * Provides a consistent JSON envelope with {@code success}, {@code status},
 * {@code message}, {@code data}, and {@code timestamp} fields.
 * Null fields are excluded from serialization via {@link JsonInclude}.
 *
 * @param <T> type of the response payload
 */
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    /** Whether the request completed successfully. */
    private final boolean success;

    /** HTTP status code mirrored inside the body for client convenience. */
    private final int status;

    /** Human-readable message, typically populated on errors. */
    private final String message;

    /** The response payload; {@code null} on error responses. */
    private final T data;

    /** Server-side timestamp of when the response was produced. */
    private final Instant timestamp;

    /**
     * Creates a successful 200 OK response wrapping the given data.
     *
     * @param <T>  payload type
     * @param data the response payload
     * @return an {@code ApiResponse} with {@code success=true} and HTTP 200
     */
    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .status(HttpStatus.OK.value())
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates a successful 201 Created response wrapping the given data.
     *
     * @param <T>  payload type
     * @param data the response payload
     * @return an {@code ApiResponse} with {@code success=true} and HTTP 201
     */
    public static <T> ApiResponse<T> created(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .status(HttpStatus.CREATED.value())
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates an error response with no data payload.
     *
     * @param <T>     phantom type (usually {@code Void})
     * @param status  HTTP status to embed in the body
     * @param message human-readable error description
     * @return an {@code ApiResponse} with {@code success=false}
     */
    public static <T> ApiResponse<T> error(HttpStatus status, String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .status(status.value())
                .message(message)
                .timestamp(Instant.now())
                .build();
    }
}
