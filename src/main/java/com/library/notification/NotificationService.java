package com.library.notification;

import com.library.wishlist.WishlistProjection;
import com.library.wishlist.WishlistRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service responsible for notifying users when a wishlisted book becomes available.
 * Notification fan-out is executed asynchronously on the {@code notificationExecutor} thread pool
 * in its own independent transaction to isolate it from the caller's transaction.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final WishlistRepository wishlistRepository;
    private final NotificationLogRepository notificationLogRepository;
    private final NotificationChannel notificationChannel;   // Strategy injection

    /**
     * Sends notifications to all users who have wishlisted the given book.
     * Steps:
     * <ol>
     *   <li>Query wishlist projections for the book.</li>
     *   <li>Persist {@link NotificationLog} entries in a single batched INSERT.</li>
     *   <li>Dispatch via the configured {@link NotificationChannel} for each user.</li>
     * </ol>
     * Runs asynchronously; returns immediately to the caller.
     *
     * @param bookId    the id of the book that became available
     * @param bookTitle the title of the book (used in the notification message)
     */
    @Async("notificationExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyWishlistedUsers(Long bookId, String bookTitle) {
        log.info("Starting wishlist notification fan-out: bookId={} title='{}'", bookId, bookTitle);

        List<WishlistProjection> wishlisters = wishlistRepository.findWishlistersByBookId(bookId);

        if (wishlisters.isEmpty()) {
            log.debug("No wishlist entries for bookId={}", bookId);
            return;
        }

        List<NotificationLog> logs = wishlisters.stream()
                .map(w -> buildNotificationLog(w, bookId, bookTitle))
                .toList();

        notificationLogRepository.saveAll(logs);   // Single batched INSERT

        wishlisters.forEach(w -> {
            String message = formatMessage(w.getUserId(), bookTitle);
            notificationChannel.dispatch(w.getUserId(), w.getEmail(), message);
        });

        log.info("Notification fan-out complete: bookId={} notified={}", bookId, wishlisters.size());
    }

    /**
     * Constructs a {@link NotificationLog} in PENDING state for the given wishlister.
     *
     * @param w         the projection containing the user's id
     * @param bookId    the id of the available book
     * @param bookTitle the title of the available book
     * @return an unsaved {@link NotificationLog} entity
     */
    private NotificationLog buildNotificationLog(WishlistProjection w, Long bookId, String bookTitle) {
        return NotificationLog.builder()
                .userId(w.getUserId())
                .bookId(bookId)
                .message(formatMessage(w.getUserId(), bookTitle))
                .status(NotificationStatus.PENDING)
                .build();
    }

    /**
     * Formats the notification message for a user.
     *
     * @param userId    the recipient's user id
     * @param bookTitle the title of the available book
     * @return the formatted notification string
     */
    private String formatMessage(Long userId, String bookTitle) {
        return String.format("Notification prepared for user_id %d: Book '%s' is now available.",
                userId, bookTitle);
    }
}
