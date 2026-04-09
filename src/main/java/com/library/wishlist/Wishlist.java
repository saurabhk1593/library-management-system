package com.library.wishlist;

import com.library.book.Book;
import com.library.common.audit.Auditable;
import com.library.user.User;
import jakarta.persistence.*;
import lombok.*;

/**
 * JPA entity representing a user's interest in a specific book.
 * A unique constraint on {@code (user_id, book_id)} ensures a user cannot wishlist
 * the same book more than once.
 */
@Entity
@Table(name = "wishlists",
       uniqueConstraints = @UniqueConstraint(
               name = "uk_wishlist_user_book",
               columnNames = {"user_id", "book_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Wishlist{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;
}
