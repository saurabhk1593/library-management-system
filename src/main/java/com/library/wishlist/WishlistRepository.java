package com.library.wishlist;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for {@link Wishlist} entities.
 * Provides duplicate-checking, removal by composite key, and lightweight
 * projection queries used by the notification fan-out logic.
 */
@Repository
public interface WishlistRepository extends JpaRepository<Wishlist, Long> {

    /**
     * Checks whether a wishlist entry already exists for the given user and book.
     *
     * @param userId the user's id
     * @param bookId the book's id
     * @return {@code true} if the entry exists
     */
    boolean existsByUserIdAndBookId(Long userId, Long bookId);

    /**
     * Deletes the wishlist entry for the specified user and book.
     *
     * @param userId the user's id
     * @param bookId the book's id
     */
    void deleteByUserIdAndBookId(Long userId, Long bookId);

    /**
     * Returns the ids of all users who have wishlisted the given book.
     *
     * @param bookId the book's id
     * @return list of user ids
     */
    @Query("SELECT w.user.id FROM Wishlist w WHERE w.book.id = :bookId")
    List<Long> findUserIdsByBookId(@Param("bookId") Long bookId);

    /**
     * Returns lightweight projections of all users who have wishlisted the given book.
     * Used by {@link com.library.notification.NotificationService} to fan out notifications
     * without loading full entity graphs.
     *
     * @param bookId the book's id
     * @return list of {@link WishlistProjection} containing userId, email, and username
     */
    @Query("""
            SELECT new com.library.wishlist.WishlistProjection(w.user.id, w.user.email, w.user.username)
            FROM Wishlist w
            WHERE w.book.id = :bookId
            """)
    List<WishlistProjection> findWishlistersByBookId(@Param("bookId") Long bookId);
}
