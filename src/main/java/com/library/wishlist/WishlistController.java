package com.library.wishlist;

import com.library.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for managing a user's book wishlist.
 * Base path: {@code /api/v1/users/{userId}/wishlist}
 */
@RestController
@RequestMapping("/api/v1/users/{userId}/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;

    /**
     * Adds a book to the specified user's wishlist.
     *
     * @param userId the id of the user
     * @param bookId the id of the book to add
     * @return 201 Created on success, 409 if already wishlisted, 404 if user or book not found
     */
    @PostMapping("/{bookId}")
    public ResponseEntity<ApiResponse<String>> addToWishlist(
            @PathVariable Long userId,
            @PathVariable Long bookId) {

        wishlistService.addToWishlist(userId, bookId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Book added to wishlist"));
    }

    /**
     * Removes a book from the specified user's wishlist.
     *
     * @param userId the id of the user
     * @param bookId the id of the book to remove
     * @return 204 No Content on success, 404 if the wishlist entry does not exist
     */
    @DeleteMapping("/{bookId}")
    public ResponseEntity<Void> removeFromWishlist(
            @PathVariable Long userId,
            @PathVariable Long bookId) {

        wishlistService.removeFromWishlist(userId, bookId);
        return ResponseEntity.noContent().build();
    }
}
