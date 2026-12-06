
package com.clinic.management.notification.repository;

import com.clinic.management.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification> findAllByUserAccountUserAccountIdOrderByCreatedAtDesc(
            Long userAccountId
    );

    List<Notification>
    findAllByUserAccountUserAccountIdAndReadFalseOrderByCreatedAtDesc(
            Long userAccountId
    );

    Optional<Notification> findByNotificationIdAndUserAccountUserAccountId(
            Long notificationId,
            Long userAccountId
    );

    long countByUserAccountUserAccountIdAndReadFalse(Long userAccountId);
}
