package com.library.book;

import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-04-08T20:27:09+0530",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.8 (Homebrew)"
)
@Component
public class BookMapperImpl implements BookMapper {

    @Override
    public Book toEntity(BookDtos.CreateBookRequest request) {
        if ( request == null ) {
            return null;
        }

        Book.BookBuilder book = Book.builder();

        book.title( request.title() );
        book.author( request.author() );
        book.isbn( request.isbn() );
        if ( request.publishedYear() != null ) {
            book.publishedYear( request.publishedYear().shortValue() );
        }

        book.deleted( false );
        book.availabilityStatus( request.availabilityStatus() != null ? request.availabilityStatus() : com.library.book.AvailabilityStatus.AVAILABLE );

        return book.build();
    }

    @Override
    public BookDtos.BookResponse toResponse(Book book) {
        if ( book == null ) {
            return null;
        }

        BookDtos.BookResponse.BookResponseBuilder bookResponse = BookDtos.BookResponse.builder();

        bookResponse.id( book.getId() );
        bookResponse.title( book.getTitle() );
        bookResponse.author( book.getAuthor() );
        bookResponse.isbn( book.getIsbn() );
        if ( book.getPublishedYear() != null ) {
            bookResponse.publishedYear( book.getPublishedYear().intValue() );
        }
        bookResponse.availabilityStatus( book.getAvailabilityStatus() );
        bookResponse.createdAt( book.getCreatedAt() );
        bookResponse.updatedAt( book.getUpdatedAt() );

        return bookResponse.build();
    }

    @Override
    public void updateEntityFromRequest(BookDtos.UpdateBookRequest request, Book book) {
        if ( request == null ) {
            return;
        }

        if ( request.title() != null ) {
            book.setTitle( request.title() );
        }
        if ( request.author() != null ) {
            book.setAuthor( request.author() );
        }
        if ( request.isbn() != null ) {
            book.setIsbn( request.isbn() );
        }
        if ( request.publishedYear() != null ) {
            book.setPublishedYear( request.publishedYear().shortValue() );
        }
        if ( request.availabilityStatus() != null ) {
            book.setAvailabilityStatus( request.availabilityStatus() );
        }
    }
}
