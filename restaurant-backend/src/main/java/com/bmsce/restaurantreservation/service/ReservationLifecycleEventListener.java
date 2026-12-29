package com.bmsce.restaurantreservation.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.bmsce.restaurantreservation.event.ReservationLifecycleEvent;

@Component
public class ReservationLifecycleEventListener {

    private static final Logger log = LoggerFactory.getLogger(ReservationLifecycleEventListener.class);

    private final EmailNotificationService emailNotificationService;

    public ReservationLifecycleEventListener(EmailNotificationService emailNotificationService) {
        this.emailNotificationService = emailNotificationService;
    }

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReservationLifecycleEvent(ReservationLifecycleEvent event) {
        try {
            emailNotificationService.sendLifecycleEmail(event);
        } catch (RuntimeException ex) {
            log.warn("Async {} email failed for reservation {}: {}",
                    event.type(), event.reservationId(), ex.getMessage());
        }
    }
}
