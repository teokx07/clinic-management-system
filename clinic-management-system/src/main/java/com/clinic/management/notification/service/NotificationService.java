
package com.clinic.management.notification.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.notification.dto.NotificationResponse;
import com.clinic.management.notification.entity.Notification;
import com.clinic.management.notification.repository.NotificationRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    @PersistenceContext
    private EntityManager entityManager;
    private final NotificationRepository notificationRepository;

    public NotificationService(
            NotificationRepository notificationRepository
    ) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public NotificationResponse createNotification(
            UserAccount recipient,
            UserAccount actor,
            String relatedEntityType,
            Long relatedEntityId,
            String title,
            String message,
            String notificationType,
            String oldValue,
            String newValue
    ) {
        if (recipient == null || recipient.getUserAccountId() == null
                || !recipient.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid active notification recipient is required."
            );
        }

        if (title == null || title.isBlank()
                || title.length() > 150) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Notification title is required and must not exceed 150 characters."
            );
        }

        if (message == null || message.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Notification message is required."
            );
        }

        if (notificationType == null || notificationType.isBlank()
                || notificationType.length() > 40) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid notification type is required."
            );
        }

        if (relatedEntityType != null
                && relatedEntityType.length() > 40) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Related entity type cannot exceed 40 characters."
            );
        }

        if (actor != null
                && actor.getUserAccountId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid notification actor."
            );
        }

        Notification notification = new Notification(
                recipient,
                actor,
                relatedEntityType,
                relatedEntityId,
                title,
                message,
                notificationType,
                oldValue,
                newValue
        );

        notification = notificationRepository.saveAndFlush(notification);

        // Reload database-generated values, including createdAt.
        entityManager.refresh(notification);

        return toNotificationResponse(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(
            UserAccount actor
    ) {
        validateActiveAccount(actor);

        return notificationRepository
                .findAllByUserAccountUserAccountIdOrderByCreatedAtDesc(
                        actor.getUserAccountId()
                )
                .stream()
                .map(this::toNotificationResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyUnreadNotifications(
            UserAccount actor
    ) {
        validateActiveAccount(actor);

        return notificationRepository
                .findAllByUserAccountUserAccountIdAndReadFalseOrderByCreatedAtDesc(
                        actor.getUserAccountId()
                )
                .stream()
                .map(this::toNotificationResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public long getMyUnreadNotificationCount(
            UserAccount actor
    ) {
        validateActiveAccount(actor);

        return notificationRepository
                .countByUserAccountUserAccountIdAndReadFalse(
                        actor.getUserAccountId()
                );
    }

    @Transactional
    public NotificationResponse markAsRead(
            Long notificationId,
            UserAccount actor
    ) {
        validateActiveAccount(actor);

        if (notificationId == null || notificationId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid notification ID is required."
            );
        }

        Notification notification = notificationRepository
                .findByNotificationIdAndUserAccountUserAccountId(
                        notificationId,
                        actor.getUserAccountId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found."
                ));

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());

            notification = notificationRepository.saveAndFlush(
                    notification
            );
        }

        return toNotificationResponse(notification);
    }

    @Transactional
    public long markAllAsRead(UserAccount actor) {
        validateActiveAccount(actor);

        List<Notification> unreadNotifications =
                notificationRepository
                        .findAllByUserAccountUserAccountIdAndReadFalseOrderByCreatedAtDesc(
                                actor.getUserAccountId()
                        );

        LocalDateTime readAt = LocalDateTime.now();

        for (Notification notification : unreadNotifications) {
            notification.setRead(true);
            notification.setReadAt(readAt);
        }

        notificationRepository.saveAll(unreadNotifications);

        return unreadNotifications.size();
    }

    private void validateActiveAccount(UserAccount actor) {
        if (actor == null
                || actor.getUserAccountId() == null
                || !actor.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "An active user account is required."
            );
        }
    }

    private NotificationResponse toNotificationResponse(
            Notification notification
    ) {
        NotificationResponse response = new NotificationResponse();

        response.setNotificationId(
                notification.getNotificationId()
        );

        response.setUserAccountId(
                notification.getUserAccount().getUserAccountId()
        );

        response.setActorUserAccountId(
                notification.getActorUserAccount() == null
                        ? null
                        : notification.getActorUserAccount()
                        .getUserAccountId()
        );

        response.setRelatedEntityType(
                notification.getRelatedEntityType()
        );

        response.setRelatedEntityId(
                notification.getRelatedEntityId()
        );

        response.setTitle(notification.getTitle());
        response.setMessage(notification.getMessage());

        response.setNotificationType(
                notification.getNotificationType()
        );

        response.setOldValue(notification.getOldValue());
        response.setNewValue(notification.getNewValue());

        response.setRead(notification.isRead());
        response.setReadAt(notification.getReadAt());
        response.setCreatedAt(notification.getCreatedAt());

        return response;
    }
}
