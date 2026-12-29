package com.bmsce.restaurantreservation.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.notifications.enabled", havingValue = "true")
public class UpcomingReservationReminderScheduler {

    private final EmailNotificationService emailNotificationService;

    public UpcomingReservationReminderScheduler(EmailNotificationService emailNotificationService) {
        this.emailNotificationService = emailNotificationService;
    }

    @Scheduled(fixedDelayString = "${app.notifications.check-interval-ms:60000}")
    public void processUpcomingReminders() {
        emailNotificationService.sendDueUpcomingReminders();
    }
}
