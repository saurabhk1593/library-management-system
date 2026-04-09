package com.library.wishlist;

import com.library.book.AvailabilityStatus;
import com.library.book.Book;
import com.library.book.BookRepository;
import com.library.common.exception.DuplicateResourceException;
import com.library.common.exception.ResourceNotFoundException;
import com.library.user.User;
import com.library.user.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("WishlistService")
class WishlistServiceTest {

    @Mock
    private WishlistRepository wishlistRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private WishlistService wishlistService;

    private User sampleUser() {
        return User.builder()
                .id(1L)
                .username("john")
                .email("john@example.com")
                .build();
    }

    private Book sampleBook() {
        return Book.builder()
                .id(1L)
                .title("Clean Code")
                .author("Robert C. Martin")
                .isbn("9780132350884")
                .publishedYear((short) 2008)
                .availabilityStatus(AvailabilityStatus.AVAILABLE)
                .deleted(false)
                .build();
    }

    // ---- ADD TO WISHLIST ----

    @Test
    @DisplayName("addToWishlist - should add successfully")
    void addToWishlist_success() {
        when(wishlistRepository.existsByUserIdAndBookId(1L, 1L)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser()));
        when(bookRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(sampleBook()));
        when(wishlistRepository.save(any(Wishlist.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatCode(() -> wishlistService.addToWishlist(1L, 1L))
                .doesNotThrowAnyException();

        verify(wishlistRepository).save(any(Wishlist.class));
    }

    @Test
    @DisplayName("addToWishlist - should throw exception when already exists")
    void addToWishlist_duplicate() {
        when(wishlistRepository.existsByUserIdAndBookId(1L, 1L)).thenReturn(true);

        assertThatThrownBy(() -> wishlistService.addToWishlist(1L, 1L))
                .isInstanceOf(DuplicateResourceException.class);

        verify(wishlistRepository, never()).save(any());
    }

    @Test
    @DisplayName("addToWishlist - should throw exception when user not found")
    void addToWishlist_userNotFound() {
        when(wishlistRepository.existsByUserIdAndBookId(1L, 1L)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> wishlistService.addToWishlist(1L, 1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User");
    }

    @Test
    @DisplayName("addToWishlist - should throw exception when book not found")
    void addToWishlist_bookNotFound() {
        when(wishlistRepository.existsByUserIdAndBookId(1L, 1L)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser()));
        when(bookRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> wishlistService.addToWishlist(1L, 1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Book");
    }

    // ---- REMOVE FROM WISHLIST ----

    @Test
    @DisplayName("removeFromWishlist - should remove successfully")
    void removeFromWishlist_success() {
        when(wishlistRepository.existsByUserIdAndBookId(1L, 1L)).thenReturn(true);

        assertThatCode(() -> wishlistService.removeFromWishlist(1L, 1L))
                .doesNotThrowAnyException();

        verify(wishlistRepository).deleteByUserIdAndBookId(1L, 1L);
    }

    @Test
    @DisplayName("removeFromWishlist - should throw exception when not found")
    void removeFromWishlist_notFound() {
        when(wishlistRepository.existsByUserIdAndBookId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> wishlistService.removeFromWishlist(1L, 1L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(wishlistRepository, never()).deleteByUserIdAndBookId(any(), any());
    }
}