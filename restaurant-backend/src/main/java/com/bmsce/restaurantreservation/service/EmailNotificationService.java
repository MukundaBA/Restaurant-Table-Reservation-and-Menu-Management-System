package com.bmsce.restaurantreservation.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.bmsce.restaurantreservation.config.NotificationProperties;
import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.Reservation;
import com.bmsce.restaurantreservation.event.ReservationLifecycleEvent;
import com.bmsce.restaurantreservation.exception.InvalidRequestException;
import com.bmsce.restaurantreservation.exception.ResourceConflictException;
import com.bmsce.restaurantreservation.exception.ResourceNotFoundException;
import com.bmsce.restaurantreservation.repository.ReservationRepository;

@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);
    private static final String CONFIRMED = "CONFIRMED";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm a");

    private final ReservationRepository reservationRepository;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final NotificationProperties properties;
    private final String mailHost;

    public EmailNotificationService(
            ReservationRepository reservationRepository,
            ObjectProvider<JavaMailSender> mailSenderProvider,
            NotificationProperties properties,
            @Value("${spring.mail.host:}") String mailHost) {
        this.reservationRepository = reservationRepository;
        this.mailSenderProvider = mailSenderProvider;
        this.properties = properties;
        this.mailHost = mailHost;
    }

    public Map<String, Object> getNotificationStatus() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("enabled", properties.isEnabled());
        status.put("smtpConfigured", isSmtpConfigured());
        status.put("leadMinutes", properties.getLeadMinutes());
        status.put("checkIntervalMs", properties.getCheckIntervalMs());
        status.put("fromAddress", properties.getFromAddress());
        return status;
    }

    @Transactional
    public Reservation sendUpcomingReminderById(Integer reservationId) {
        Reservation reservation = reservationRepository.findForUpdateByReservationId(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", reservationId));
        return sendUpcomingReminder(reservation, LocalDateTime.now());
    }

    @Transactional
    public int sendDueUpcomingReminders() {
        if (!isSmtpConfigured()) {
            log.debug("Skipping scheduled reservation reminders because spring.mail.host is not configured.");
            return 0;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowEnd = now.plusMinutes(Math.max(1, properties.getLeadMinutes()));
        LocalDate startDate = now.toLocalDate();
        LocalDate endDate = windowEnd.toLocalDate();

        List<Reservation> candidates = reservationRepository.findPendingReminderCandidates(startDate, endDate);
        int sentCount = 0;

        for (Reservation candidate : candidates) {
            LocalDateTime start = LocalDateTime.of(candidate.getReservationDate(), candidate.getStartTime());
            if (!start.isBefore(now) && !start.isAfter(windowEnd)) {
                try {
                    Reservation locked = reservationRepository
                            .findForUpdateByReservationId(candidate.getReservationId())
                            .orElse(null);
                    if (locked != null
                            && locked.getReminderSentAt() == null
                            && CONFIRMED.equals(locked.getStatus())
                            && isEmailOptedIn(locked.getCustomer())) {
                        sendUpcomingReminder(locked, now);
                        sentCount++;
                    }
                } catch (RuntimeException ex) {
                    log.warn("Failed to send reminder for reservation ID {}: {}",
                            candidate.getReservationId(), ex.getMessage());
                }
            }
        }

        if (sentCount > 0) {
            log.info("Sent {} upcoming reservation reminder email(s).", sentCount);
        }
        return sentCount;
    }

    private Reservation sendUpcomingReminder(Reservation reservation, LocalDateTime now) {
        if (!CONFIRMED.equals(reservation.getStatus())) {
            throw new ResourceConflictException(
                    "Upcoming reservation reminders can only be sent for confirmed reservations");
        }

        LocalDateTime start = LocalDateTime.of(reservation.getReservationDate(), reservation.getStartTime());
        if (start.isBefore(now)) {
            throw new ResourceConflictException(
                    "Cannot send an upcoming reminder for a reservation that has already started or passed");
        }

        Customer customer = reservation.getCustomer();
        String recipient = customer != null && customer.getEmail() != null ? customer.getEmail().strip() : "";
        if (recipient.isEmpty()) {
            throw new InvalidRequestException("customer.email",
                    "Customer does not have an email address on file");
        }
        if (!isEmailOptedIn(customer)) {
            throw new ResourceConflictException(
                    "Customer has opted out of email notifications");
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (!isSmtpConfigured() || mailSender == null) {
            throw new ResourceConflictException(
                    "Email delivery is not configured. Set MAIL_HOST, MAIL_PORT, MAIL_USERNAME, and MAIL_PASSWORD.");
        }

        SimpleMailMessage message = buildReminderMessage(reservation, recipient);
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            log.error("SMTP failure sending reminder for reservation ID {}: {}",
                    reservation.getReservationId(), ex.getMessage());
            throw new ResourceConflictException("Failed to send reminder email via SMTP: " + ex.getMessage());
        }

        reservation.setReminderSentAt(now);
        return reservationRepository.save(reservation);
    }

    private SimpleMailMessage buildReminderMessage(Reservation reservation, String recipient) {
        Customer customer = reservation.getCustomer();
        DiningTable table = reservation.getDiningTable();
        String restaurantName = properties.getRestaurantName();
        String code = reservation.getReservationCode() != null
                ? reservation.getReservationCode()
                : "#" + reservation.getReservationId();
        String dateText = reservation.getReservationDate().format(DATE_FORMAT);
        String startText = reservation.getStartTime().format(TIME_FORMAT);
        String endText = reservation.getEndTime().format(TIME_FORMAT);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.getFromAddress());
        message.setTo(recipient);
        message.setSubject(String.format("Reminder: Upcoming reservation %s at %s", code, restaurantName));

        StringBuilder body = new StringBuilder();
        body.append("Hello ").append(customer.getCustomerName()).append(",\n\n")
                .append("This is a friendly reminder about your upcoming reservation at ")
                .append(restaurantName).append(".\n\n")
                .append("Reservation Code: ").append(code).append("\n")
                .append("Date: ").append(dateText).append("\n")
                .append("Time: ").append(startText).append(" - ").append(endText).append("\n")
                .append("Table: Table ").append(table.getTableNumber());
        if (StringUtils.hasText(table.getSectionName())) {
            body.append(" (").append(table.getSectionName()).append(")");
        }
        body.append("\n")
                .append("Guests: ").append(reservation.getGuestCount()).append("\n");
        if (StringUtils.hasText(reservation.getSpecialRequest())) {
            body.append("Special Request: ").append(reservation.getSpecialRequest().strip()).append("\n");
        }
        body.append("\nWe look forward to welcoming you!\n")
                .append("If your plans change, please contact the restaurant to update or cancel your booking.\n\n")
                .append("Warm regards,\n")
                .append(restaurantName);

        message.setText(body.toString());
        return message;
    }

    public boolean sendLifecycleEmail(ReservationLifecycleEvent event) {
        if (!properties.isEnabled()) {
            log.debug("Skipping {} email for reservation {} because notifications are disabled.",
                    event.type(), event.reservationId());
            return false;
        }
        if (!event.emailNotificationsEnabled()) {
            log.debug("Skipping {} email for reservation {} because customer opted out.",
                    event.type(), event.reservationId());
            return false;
        }
        String recipient = event.customerEmail() != null ? event.customerEmail().strip() : "";
        if (recipient.isEmpty()) {
            log.debug("Skipping {} email for reservation {} because customer has no email.",
                    event.type(), event.reservationId());
            return false;
        }
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (!isSmtpConfigured() || mailSender == null) {
            log.debug("Skipping {} email for reservation {} because SMTP is not configured.",
                    event.type(), event.reservationId());
            return false;
        }

        SimpleMailMessage message = buildLifecycleMessage(event, recipient);
        try {
            mailSender.send(message);
            log.info("Sent {} email for reservation {} to {}", event.type(), event.reservationCode(), recipient);
            return true;
        } catch (MailException ex) {
            log.warn("Failed to send {} email for reservation {}: {}",
                    event.type(), event.reservationId(), ex.getMessage());
            return false;
        }
    }

    private SimpleMailMessage buildLifecycleMessage(ReservationLifecycleEvent event, String recipient) {
        String restaurantName = properties.getRestaurantName();
        String dateText = event.reservationDate().format(DATE_FORMAT);
        String startText = event.startTime().format(TIME_FORMAT);
        String endText = event.endTime().format(TIME_FORMAT);
        String tableLabel = event.tableNumber() != null ? "Table " + event.tableNumber() : "Assigned table";
        if (StringUtils.hasText(event.sectionName())) {
            tableLabel += " (" + event.sectionName() + ")";
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.getFromAddress());
        message.setTo(recipient);

        StringBuilder body = new StringBuilder();
        body.append("Hello ").append(event.customerName()).append(",\n\n");

        switch (event.type()) {
            case CREATED -> {
                message.setSubject(String.format("Reservation Confirmed: %s at %s",
                        event.reservationCode(), restaurantName));
                body.append("Your reservation at ").append(restaurantName).append(" is confirmed!\n\n");
            }
            case UPDATED -> {
                message.setSubject(String.format("Reservation Updated: %s at %s",
                        event.reservationCode(), restaurantName));
                body.append("Your reservation at ").append(restaurantName).append(" has been updated.\n\n");
                if (event.previousDate() != null && event.previousStartTime() != null) {
                    body.append("Previous Schedule: ")
                            .append(event.previousDate().format(DATE_FORMAT)).append(", ")
                            .append(event.previousStartTime().format(TIME_FORMAT));
                    if (event.previousEndTime() != null) {
                        body.append(" - ").append(event.previousEndTime().format(TIME_FORMAT));
                    }
                    if (event.previousTableNumber() != null) {
                        body.append(" (Table ").append(event.previousTableNumber()).append(")");
                    }
                    body.append("\n\nUpdated Details:\n");
                }
            }
            case CANCELLED -> {
                message.setSubject(String.format("Reservation Cancelled: %s at %s",
                        event.reservationCode(), restaurantName));
                body.append("Your reservation at ").append(restaurantName)
                        .append(" has been cancelled and the table has been released.\n\n");
            }
            case CHECKED_IN -> {
                message.setSubject(String.format("Welcome to %s — Checked In (%s)",
                        restaurantName, event.reservationCode()));
                body.append("Welcome! You have been checked in for your reservation at ")
                        .append(restaurantName).append(".\n\n");
            }
        }

        body.append("Reservation Code: ").append(event.reservationCode()).append("\n")
                .append("Date: ").append(dateText).append("\n")
                .append("Time: ").append(startText).append(" - ").append(endText).append("\n")
                .append("Table: ").append(tableLabel).append("\n")
                .append("Guests: ").append(event.guestCount()).append("\n");
        if (StringUtils.hasText(event.specialRequest())) {
            body.append("Special Request: ").append(event.specialRequest().strip()).append("\n");
        }

        body.append("\nWarm regards,\n").append(restaurantName);
        message.setText(body.toString());
        return message;
    }

    private boolean isEmailOptedIn(Customer customer) {
        return customer != null && !Boolean.FALSE.equals(customer.getEmailNotificationsEnabled());
    }

    private boolean isSmtpConfigured() {
        return StringUtils.hasText(mailHost) && mailSenderProvider.getIfAvailable() != null;
    }
}
