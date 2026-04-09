package com.library.notification;

/**
 * Lifecycle status of a {@link NotificationLog} entry.
 */
public enum NotificationStatus {
    /** Notification has been recorded but not yet dispatched. */
    PENDING,
    /** Notification was successfully delivered via the configured channel. */
    SENT,
    /** Notification dispatch failed; may be retried. */
    FAILED
}
