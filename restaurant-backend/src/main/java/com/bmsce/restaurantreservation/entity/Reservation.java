package com.bmsce.restaurantreservation.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "reservations")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reservation_id")
    private Integer reservationId;

    @Size(max = 50, message = "Reservation code cannot exceed 50 characters")
    @Column(name = "reservation_code", nullable = false, unique = true, length = 50)
    private String reservationCode;

    @NotNull(message = "Customer is required")
    @ManyToOne(optional = false)
    @JoinColumn(name = "customer_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_reservations_customer"))
    private Customer customer;

    @NotNull(message = "Dining table is required")
    @ManyToOne(optional = false)
    @JoinColumn(name = "table_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_reservations_table"))
    private DiningTable diningTable;

    @NotNull(message = "Reservation date is required")
    @Column(name = "reservation_date", nullable = false)
    private LocalDate reservationDate;

    @NotNull(message = "Start time is required")
    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @NotNull(message = "End time is required")
    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @NotNull(message = "Guest count is required")
    @Positive(message = "Guest count must be positive")
    @Column(name = "guest_count", nullable = false)
    private Integer guestCount;

    // The service assigns the initial status when the request omits it.
    @Pattern(regexp = "CONFIRMED|CANCELLED|CHECKED_IN",
            message = "Status must be CONFIRMED, CANCELLED or CHECKED_IN")
    @Column(nullable = false, length = 30)
    private String status;

    @Size(max = 500, message = "Special request cannot exceed 500 characters")
    @Column(name = "special_request", length = 500)
    private String specialRequest;

    @Column(name = "reminder_sent_at")
    private LocalDateTime reminderSentAt;

    public Reservation() {
    }

    public Reservation(String reservationCode, Customer customer, DiningTable diningTable,
                       LocalDate reservationDate, LocalTime startTime, LocalTime endTime,
                       Integer guestCount, String status, String specialRequest) {
        this.reservationCode = reservationCode;
        this.customer = customer;
        this.diningTable = diningTable;
        this.reservationDate = reservationDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.guestCount = guestCount;
        this.status = status;
        this.specialRequest = specialRequest;
    }

    public Integer getReservationId() {
        return reservationId;
    }

    public void setReservationId(Integer reservationId) {
        this.reservationId = reservationId;
    }

    public String getReservationCode() {
        return reservationCode;
    }

    public void setReservationCode(String reservationCode) {
        this.reservationCode = reservationCode;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public DiningTable getDiningTable() {
        return diningTable;
    }

    public void setDiningTable(DiningTable diningTable) {
        this.diningTable = diningTable;
    }

    public LocalDate getReservationDate() {
        return reservationDate;
    }

    public void setReservationDate(LocalDate reservationDate) {
        this.reservationDate = reservationDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public Integer getGuestCount() {
        return guestCount;
    }

    public void setGuestCount(Integer guestCount) {
        this.guestCount = guestCount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getSpecialRequest() {
        return specialRequest;
    }

    public void setSpecialRequest(String specialRequest) {
        this.specialRequest = specialRequest;
    }

    public LocalDateTime getReminderSentAt() {
        return reminderSentAt;
    }

    public void setReminderSentAt(LocalDateTime reminderSentAt) {
        this.reminderSentAt = reminderSentAt;
    }
}
