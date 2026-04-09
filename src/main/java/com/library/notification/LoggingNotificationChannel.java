package com.library.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@link NotificationChannel} implementation that logs notifications to SLF4J.
 * Used as the default channel in the current deployment; swap for an email or push
 * implementation by providing an alternative bean.
 */
@Slf4j
@Component
public class LoggingNotificationChannel implements NotificationChannel {

    /**
     * Writes the notification as an INFO-level log entry.
     *
     * @param userId  the recipient's user id
     * @param email   the recipient's email address
     * @param message the notification text to log
     */
    @Override
    public void dispatch(Long userId, String email, String message) {
        // Per the spec: "log a notification message for each"
        log.info("[NOTIFICATION] userId={} email={} | {}", userId, email, message);
    }
}
