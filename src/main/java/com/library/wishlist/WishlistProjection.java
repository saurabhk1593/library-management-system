package com.library.wishlist;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Lightweight projection used to retrieve wishlister details for notification fan-out.
 * Avoids loading full {@link com.library.user.User} and {@link com.library.wishlist.Wishlist}
 * entities when only user contact info is needed.
 */
@Getter
@AllArgsConstructor
public class WishlistProjection {
    /** The wishlisting user's primary key. */
    private final Long userId;
    /** The wishlisting user's email address, used as the notification recipient. */
    private final String email;
    /** The wishlisting user's display name. */
    private final String username;
}
