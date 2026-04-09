package com.library.notification;

/**
 * Strategy interface for sending notifications to users.
 * Implementations can deliver messages via different channels (e.g., logging, email, push).
 * The active implementation is injected into {@link NotificationService} by Spring.
 */
public interface NotificationChannel {

    /**
     * Delivers a notification message to the specified user.
     *
     * @param userId  the recipient's user id
     * @param email   the recipient's email address
     * @param message the notification text to deliver
     */
    void dispatch(Long userId, String email, String message);
}
