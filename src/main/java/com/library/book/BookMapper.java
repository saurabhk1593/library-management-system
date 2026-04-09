package com.library.book;

import com.library.book.BookDtos.BookResponse;
import com.library.book.BookDtos.CreateBookRequest;
import org.mapstruct.*;

/**
 * MapStruct mapper for converting between {@link Book} entity and its DTOs.
 * Spring injects this as a component; unmapped target fields are silently ignored.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface BookMapper {

    /**
     * Maps a creation request to a new {@link Book} entity.
     * Sets {@code deleted=false} and defaults {@code availabilityStatus} to
     * {@link com.library.book.AvailabilityStatus#AVAILABLE} when not provided.
     *
     * @param request the incoming create request
     * @return a transient {@link Book} ready to be persisted
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "deleted", constant = "false")
    @Mapping(target = "deletedAt", ignore = true)
    @Mapping(target = "availabilityStatus",
             expression = "java(request.availabilityStatus() != null ? request.availabilityStatus() : com.library.book.AvailabilityStatus.AVAILABLE)")
    Book toEntity(CreateBookRequest request);

    /**
     * Maps a {@link Book} entity to its outbound response DTO.
     *
     * @param book the entity to convert
     * @return the corresponding {@link BookResponse}
     */
    BookResponse toResponse(Book book);

    /**
     * Applies non-null fields from an update request onto an existing {@link Book} entity.
     * Fields that are {@code null} in the request are left unchanged on the entity.
     *
     * @param request the partial update request
     * @param book    the entity to patch in-place
     */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromRequest(BookDtos.UpdateBookRequest request, @MappingTarget Book book);
}
