package com.library.common.response;

import lombok.Builder;
import lombok.Getter;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Pagination envelope returned by list endpoints.
 * Wraps the current page of results together with metadata needed
 * for clients to implement pagination controls.
 *
 * @param <T> type of the items in the page
 */
@Getter
@Builder
public class PagedResponse<T> {

    /** Items on the current page. */
    private final List<T> content;

    /** Zero-based index of the current page. */
    private final int page;

    /** Maximum number of items per page. */
    private final int size;

    /** Total number of items across all pages. */
    private final long totalElements;

    /** Total number of pages. */
    private final int totalPages;

    /** {@code true} if this is the last page. */
    private final boolean last;

    /**
     * Converts a Spring Data {@link Page} into a {@code PagedResponse}.
     *
     * @param <T>  item type
     * @param page the Spring Data page to wrap
     * @return a {@code PagedResponse} populated with the page's content and metadata
     */
    public static <T> PagedResponse<T> from(Page<T> page) {
        return PagedResponse.<T>builder()
                .content(page.getContent())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }
}
