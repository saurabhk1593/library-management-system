package com.library.book;

import com.library.book.BookDtos.*;
import com.library.common.exception.DuplicateResourceException;
import com.library.common.exception.ResourceNotFoundException;
import com.library.common.response.PagedResponse;
import com.library.notification.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Year;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookService")
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private BookMapper bookMapper;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private BookService bookService;

    private Book sampleBook;
    private BookResponse sampleResponse;

    @BeforeEach
    void setUp() {
        sampleBook = Book.builder()
                .id(1L)
                .title("Clean Code")
                .author("Robert C. Martin")
                .isbn("9780132350884")
                .publishedYear((short) 2008)
                .availabilityStatus(AvailabilityStatus.AVAILABLE)
                .deleted(false)
                .build();

        sampleResponse = BookResponse.builder()
                .id(1L)
                .title("Clean Code")
                .author("Robert C. Martin")
                .isbn("9780132350884")
                .publishedYear(2008)
                .availabilityStatus(AvailabilityStatus.AVAILABLE)
                .build();
    }

    // ---- CREATE ----

    @Test
    @DisplayName("createBook - should create book successfully")
    void createBook_success() {
        CreateBookRequest request = new CreateBookRequest(
                "Clean Code", "Robert C. Martin", "9780132350884", 2008, null);

        when(bookMapper.toEntity(request)).thenReturn(sampleBook);
        when(bookRepository.save(any(Book.class))).thenReturn(sampleBook);
        when(bookMapper.toResponse(sampleBook)).thenReturn(sampleResponse);

        BookResponse result = bookService.createBook(request);

        assertThat(result.getTitle()).isEqualTo("Clean Code");
        assertThat(result.getAuthor()).isEqualTo("Robert C. Martin");
        verify(bookRepository).save(any(Book.class));
    }

    @Test
    @DisplayName("createBook - should throw exception for future published year")
    void createBook_futureYear() {
        int futureYear = Year.now().getValue() + 2;
        CreateBookRequest request = new CreateBookRequest(
                "Future Book", "Author", "9780132350884", futureYear, null);

        assertThatThrownBy(() -> bookService.createBook(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("future");

        verify(bookRepository, never()).save(any());
    }

    @Test
    @DisplayName("createBook - should allow current year")
    void createBook_currentYear() {
        int currentYear = Year.now().getValue();
        CreateBookRequest request = new CreateBookRequest(
                "New Book", "Author", "9780132350884", currentYear, null);

        when(bookMapper.toEntity(request)).thenReturn(sampleBook);
        when(bookRepository.save(any(Book.class))).thenReturn(sampleBook);
        when(bookMapper.toResponse(sampleBook)).thenReturn(sampleResponse);

        assertThatCode(() -> bookService.createBook(request)).doesNotThrowAnyException();
        verify(bookRepository).save(any(Book.class));
    }

    // ---- READ ----

    @Test
    @DisplayName("getBook - should return book when found")
    void getBook_found() {
        when(bookRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(sampleBook));
        when(bookMapper.toResponse(sampleBook)).thenReturn(sampleResponse);

        BookResponse result = bookService.getBook(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getTitle()).isEqualTo("Clean Code");
    }

    @Test
    @DisplayName("getBook - should throw exception when not found")
    void getBook_notFound() {
        when(bookRepository.findByIdAndDeletedFalse(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.getBook(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("listBooks - should return paginated list")
    void listBooks_success() {
        Page<Book> page = new PageImpl<>(List.of(sampleBook));
        when(bookRepository.findAllWithFilters(any(), any(), any(Pageable.class))).thenReturn(page);
        when(bookMapper.toResponse(any(Book.class))).thenReturn(sampleResponse);

        PagedResponse<BookResponse> result = bookService.listBooks(null, null, 0, 20);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    // ---- UPDATE ----

    @Test
    @DisplayName("updateBook - should update book successfully")
    void updateBook_success() {
        UpdateBookRequest request = new UpdateBookRequest("New Title", null, null, null, null);

        when(bookRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(sampleBook));
        when(bookRepository.save(any(Book.class))).thenReturn(sampleBook);
        when(bookMapper.toResponse(any(Book.class))).thenReturn(sampleResponse);

        BookResponse result = bookService.updateBook(1L, request);

        assertThat(result).isNotNull();
        verify(bookMapper).updateEntityFromRequest(eq(request), any(Book.class));
    }

    @Test
    @DisplayName("updateBook - should trigger notification when BORROWED to AVAILABLE")
    void updateBook_triggersNotification() {
        sampleBook.setAvailabilityStatus(AvailabilityStatus.BORROWED);
        UpdateBookRequest request = new UpdateBookRequest(null, null, null, null, AvailabilityStatus.AVAILABLE);

        when(bookRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(sampleBook));
        when(bookRepository.save(any(Book.class))).thenReturn(sampleBook);
        when(bookMapper.toResponse(any(Book.class))).thenReturn(sampleResponse);

        bookService.updateBook(1L, request);

        verify(notificationService).notifyWishlistedUsers(eq(1L), eq("Clean Code"));
    }

    @Test
    @DisplayName("updateBook - should NOT trigger notification when AVAILABLE to BORROWED")
    void updateBook_noNotification() {
        sampleBook.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
        UpdateBookRequest request = new UpdateBookRequest(null, null, null, null, AvailabilityStatus.BORROWED);

        when(bookRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(sampleBook));
        when(bookRepository.save(any(Book.class))).thenReturn(sampleBook);
        when(bookMapper.toResponse(any(Book.class))).thenReturn(sampleResponse);

        bookService.updateBook(1L, request);

        verify(notificationService, never()).notifyWishlistedUsers(any(), any());
    }

    @Test
    @DisplayName("updateBook - should throw exception for future published year")
    void updateBook_futureYear() {
        int futureYear = Year.now().getValue() + 2;
        UpdateBookRequest request = new UpdateBookRequest(null, null, null, futureYear, null);

        assertThatThrownBy(() -> bookService.updateBook(1L, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("future");

        verify(bookRepository, never()).save(any());
    }

    // ---- DELETE ----

    @Test
    @DisplayName("deleteBook - should soft delete successfully")
    void deleteBook_success() {
        when(bookRepository.softDeleteById(1L)).thenReturn(1);

        assertThatCode(() -> bookService.deleteBook(1L)).doesNotThrowAnyException();
        verify(bookRepository).softDeleteById(1L);
    }

    @Test
    @DisplayName("deleteBook - should throw exception when not found")
    void deleteBook_notFound() {
        when(bookRepository.softDeleteById(99L)).thenReturn(0);

        assertThatThrownBy(() -> bookService.deleteBook(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---- SEARCH ----

    @Test
    @DisplayName("searchBooks - should return matching results")
    void searchBooks_success() {
        Page<Book> page = new PageImpl<>(List.of(sampleBook));
        when(bookRepository.searchByTitleOrAuthor(eq("clean"), any(Pageable.class))).thenReturn(page);
        when(bookMapper.toResponse(any(Book.class))).thenReturn(sampleResponse);

        PagedResponse<BookResponse> result = bookService.searchBooks("clean", 0, 20);

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("searchBooks - should throw exception for blank query")
    void searchBooks_blankQuery() {
        assertThatThrownBy(() -> bookService.searchBooks("   ", 0, 20))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("blank");
    }
}
