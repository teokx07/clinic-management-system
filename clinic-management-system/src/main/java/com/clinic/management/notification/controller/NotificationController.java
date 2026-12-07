package com.clinic.management.notification.controller;

import com.clinic.management.notification.service.NotificationService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/patient/notifications")
    public String viewNotifications(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model
    ) {
        model.addAttribute(
                "notifications",
                notificationService.getMyNotifications(userDetails.getUserAccount())
        );
        model.addAttribute(
                "unreadCount",
                notificationService.getMyUnreadNotificationCount(userDetails.getUserAccount())
        );
        return "patient/notifications";
    }

    @PostMapping("/patient/notifications/{notificationId}/read")
    public String markAsRead(
            @PathVariable Long notificationId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            RedirectAttributes redirectAttributes
    ) {
        try {
            notificationService.markAsRead(
                    notificationId, userDetails.getUserAccount()
            );
            redirectAttributes.addFlashAttribute("successMessage", "Notification marked as read.");
        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/patient/notifications";
    }

    @PostMapping("/patient/notifications/read-all")
    public String markAllAsRead(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        notificationService.markAllAsRead(userDetails.getUserAccount());
        return "redirect:/patient/notifications";
    }
}
