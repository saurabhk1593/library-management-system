package com.library.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for {@link NotificationLog} entries.
 * Supports status-based queries and bulk status updates for retry workflows.
 */
@Repository
public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {

    /**
     * Returns all notification log entries with the given status.
     * Used to find PENDING or FAILED notifications for retry processing.
     *
     * @param status the status to filter by
     * @return list of matching notification logs
     */
    List<NotificationLog> findByStatus(NotificationStatus status);

    /**
     * Updates the status of multiple notification log entries in a single query.
     *
     * @param ids    the ids of the log entries to update
     * @param status the new status to apply
     * @return the number of rows updated
     */
    @Modifying
    @Query("UPDATE NotificationLog n SET n.status = :status WHERE n.id IN :ids")
    int bulkUpdateStatus(@Param("ids") List<Long> ids, @Param("status") NotificationStatus status);
}
