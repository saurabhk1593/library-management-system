package com.library.wishlist;

import com.library.book.Book;
import com.library.book.BookRepository;
import com.library.common.exception.DuplicateResourceException;
import com.library.common.exception.ResourceNotFoundException;
import com.library.user.User;
import com.library.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service layer for managing user wishlists.
 * Ensures referential integrity by validating both user and book existence before
 * creating or removing wishlist entries. Duplicate entries are rejected with a 409 Conflict.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;

    /**
     * Adds a book to a user's wishlist.
     *
     * @param userId the id of the user
     * @param bookId the id of the book to wishlist
     * @throws DuplicateResourceException if the user has already wishlisted this book
     * @throws ResourceNotFoundException  if the user or book does not exist
     */
    @Transactional
    public void addToWishlist(Long userId, Long bookId) {
        if (wishlistRepository.existsByUserIdAndBookId(userId, bookId)) {
            throw new DuplicateResourceException(
                    "User " + userId + " already wishlisted book " + bookId);
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        Book book = bookRepository.findByIdAndDeletedFalse(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found: " + bookId));

        Wishlist entry = Wishlist.builder().user(user).book(book).build();
        wishlistRepository.save(entry);
        log.info("Wishlist entry created: userId={} bookId={}", userId, bookId);
    }

    /**
     * Removes a book from a user's wishlist.
     *
     * @param userId the id of the user
     * @param bookId the id of the book to remove
     * @throws ResourceNotFoundException if no wishlist entry exists for the given user and book
     */
    @Transactional
    public void removeFromWishlist(Long userId, Long bookId) {
        if (!wishlistRepository.existsByUserIdAndBookId(userId, bookId)) {
            throw new ResourceNotFoundException(
                    "Wishlist entry not found for userId=" + userId + " bookId=" + bookId);
        }
        wishlistRepository.deleteByUserIdAndBookId(userId, bookId);
        log.info("Wishlist entry removed: userId={} bookId={}", userId, bookId);
    }
}
