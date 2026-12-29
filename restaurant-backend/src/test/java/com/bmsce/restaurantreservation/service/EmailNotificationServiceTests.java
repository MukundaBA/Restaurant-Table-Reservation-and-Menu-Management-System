package com.bmsce.restaurantreservation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import com.bmsce.restaurantreservation.config.NotificationProperties;
import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.Reservation;
import com.bmsce.restaurantreservation.event.ReservationLifecycleEvent;
import com.bmsce.restaurantreservation.exception.InvalidRequestException;
import com.bmsce.restaurantreservation.exception.ResourceConflictException;
import com.bmsce.restaurantreservation.repository.ReservationRepository;

class EmailNotificationServiceTests {

    private ReservationRepository reservationRepository;
    private JavaMailSender mailSender;
    private ObjectProvider<JavaMailSender> mailSenderProvider;
    private NotificationProperties properties;
    private EmailNotificationService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        reservationRepository = mock(ReservationRepository.class);
        mailSender = mock(JavaMailSender.class);
        mailSenderProvider = mock(ObjectProvider.class);
        properties = new NotificationProperties();
        properties.setEnabled(true);
        properties.setFromAddress("noreply@dineflow.test");
        properties.setLeadMinutes(120);
        properties.setRestaurantName("DineFlow Test");

        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(reservationRepository.save(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service = new EmailNotificationService(
                reservationRepository, mailSenderProvider, properties, "smtp.example.com");
    }

    @Test
    void sendsUpcomingReminderToCustomerEmailAndRecordsTimestamp() {
        Reservation reservation = buildReservation(
                10, "CONFIRMED", "guest@example.org", LocalDate.now().plusDays(1), LocalTime.of(18, 0));
        when(reservationRepository.findForUpdateByReservationId(10)).thenReturn(Optional.of(reservation));

        Reservation updated = service.sendUpcomingReminderById(10);

        ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(messageCaptor.capture());
        SimpleMailMessage sent = messageCaptor.getValue();
        assertThat(sent.getTo()).containsExactly("guest@example.org");
        assertThat(sent.getFrom()).isEqualTo("noreply@dineflow.test");
        assertThat(sent.getSubject()).contains("RES-10").contains("DineFlow Test");
        assertThat(sent.getText()).contains("Isha Rao").contains("Table 5").contains("Window seat");
        assertThat(updated.getReminderSentAt()).isNotNull();
    }

    @Test
    void rejectsReminderWhenCustomerHasNoEmail() {
        Reservation reservation = buildReservation(
                11, "CONFIRMED", null, LocalDate.now().plusDays(1), LocalTime.of(18, 0));
        when(reservationRepository.findForUpdateByReservationId(11)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> service.sendUpcomingReminderById(11))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("email");
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void rejectsReminderForNonConfirmedReservation() {
        Reservation reservation = buildReservation(
                12, "CANCELLED", "guest@example.org", LocalDate.now().plusDays(1), LocalTime.of(18, 0));
        when(reservationRepository.findForUpdateByReservationId(12)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> service.sendUpcomingReminderById(12))
                .isInstanceOf(ResourceConflictException.class)
                .hasMessageContaining("confirmed");
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void rejectsReminderWhenSmtpIsNotConfigured() {
        EmailNotificationService unconfigured = new EmailNotificationService(
                reservationRepository, mailSenderProvider, properties, "");
        Reservation reservation = buildReservation(
                13, "CONFIRMED", "guest@example.org", LocalDate.now().plusDays(1), LocalTime.of(18, 0));
        when(reservationRepository.findForUpdateByReservationId(13)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> unconfigured.sendUpcomingReminderById(13))
                .isInstanceOf(ResourceConflictException.class)
                .hasMessageContaining("MAIL_HOST");
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void scheduledRunSendsOnlyReservationsInsideLeadWindow() {
        LocalDateTime soon = LocalDateTime.now().plusMinutes(30).withSecond(0).withNano(0);
        LocalDateTime later = LocalDateTime.now().plusHours(5).withSecond(0).withNano(0);

        Reservation due = buildReservation(20, "CONFIRMED", "soon@example.org", soon.toLocalDate(), soon.toLocalTime());
        Reservation far = buildReservation(21, "CONFIRMED", "later@example.org", later.toLocalDate(), later.toLocalTime());

        when(reservationRepository.findPendingReminderCandidates(any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(due, far));
        when(reservationRepository.findForUpdateByReservationId(20)).thenReturn(Optional.of(due));

        int sent = service.sendDueUpcomingReminders();

        assertThat(sent).isEqualTo(1);
        verify(mailSender).send(any(SimpleMailMessage.class));
        assertThat(due.getReminderSentAt()).isNotNull();
        assertThat(far.getReminderSentAt()).isNull();
    }

    @Test
    void rejectsManualReminderWhenCustomerOptedOut() {
        Reservation reservation = buildReservation(
                30, "CONFIRMED", "optout@example.org", LocalDate.now().plusDays(1), LocalTime.of(18, 0));
        reservation.getCustomer().setEmailNotificationsEnabled(false);
        when(reservationRepository.findForUpdateByReservationId(30)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> service.sendUpcomingReminderById(30))
                .isInstanceOf(ResourceConflictException.class)
                .hasMessageContaining("opted out");
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void sendsLifecycleEmailsForCreatedUpdatedCancelledAndCheckedIn() {
        Reservation reservation = buildReservation(
                40, "CONFIRMED", "guest@example.org", LocalDate.now().plusDays(2), LocalTime.of(19, 0));

        assertThat(service.sendLifecycleEmail(
                ReservationLifecycleEvent.from(reservation, ReservationLifecycleEvent.Type.CREATED))).isTrue();
        assertThat(service.sendLifecycleEmail(
                ReservationLifecycleEvent.from(
                        reservation,
                        ReservationLifecycleEvent.Type.UPDATED,
                        LocalDate.now().plusDays(1),
                        LocalTime.of(18, 0),
                        LocalTime.of(20, 0),
                        4))).isTrue();
        assertThat(service.sendLifecycleEmail(
                ReservationLifecycleEvent.from(reservation, ReservationLifecycleEvent.Type.CANCELLED))).isTrue();
        assertThat(service.sendLifecycleEmail(
                ReservationLifecycleEvent.from(reservation, ReservationLifecycleEvent.Type.CHECKED_IN))).isTrue();

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, org.mockito.Mockito.times(4)).send(captor.capture());
        List<SimpleMailMessage> sent = captor.getAllValues();
        assertThat(sent.get(0).getSubject()).contains("Confirmed");
        assertThat(sent.get(1).getSubject()).contains("Updated");
        assertThat(sent.get(1).getText()).contains("Previous Schedule").contains("Table 4");
        assertThat(sent.get(2).getSubject()).contains("Cancelled");
        assertThat(sent.get(3).getSubject()).contains("Checked In");
    }

    @Test
    void skipsLifecycleEmailWhenCustomerOptedOut() {
        Reservation reservation = buildReservation(
                41, "CONFIRMED", "guest@example.org", LocalDate.now().plusDays(2), LocalTime.of(19, 0));
        reservation.getCustomer().setEmailNotificationsEnabled(false);

        boolean sent = service.sendLifecycleEmail(
                ReservationLifecycleEvent.from(reservation, ReservationLifecycleEvent.Type.CREATED));

        assertThat(sent).isFalse();
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    private Reservation buildReservation(int id, String status, String email, LocalDate date, LocalTime start) {
        Customer customer = new Customer("Isha Rao", "9876543210", email, null);
        customer.setCustomerId(1);
        DiningTable table = new DiningTable(5, 4, "Courtyard", "AVAILABLE");
        table.setTableId(2);
        Reservation reservation = new Reservation(
                "RES-" + id,
                customer,
                table,
                date,
                start,
                start.plusHours(1),
                2,
                status,
                "Window seat");
        reservation.setReservationId(id);
        return reservation;
    }
}
