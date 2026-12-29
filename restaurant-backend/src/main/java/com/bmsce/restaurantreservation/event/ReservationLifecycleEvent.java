package com.bmsce.restaurantreservation.event;

import java.time.LocalDate;
import java.time.LocalTime;

import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.Reservation;

public record ReservationLifecycleEvent(
        Type type,
        Integer reservationId,
        String reservationCode,
        String customerName,
        String customerEmail,
        boolean emailNotificationsEnabled,
        Integer tableNumber,
        String sectionName,
        LocalDate reservationDate,
        LocalTime startTime,
        LocalTime endTime,
        Integer guestCount,
        String specialRequest,
        LocalDate previousDate,
        LocalTime previousStartTime,
        LocalTime previousEndTime,
        Integer previousTableNumber
) {
    public enum Type {
        CREATED,
        UPDATED,
        CANCELLED,
        CHECKED_IN
    }

    public static ReservationLifecycleEvent from(Reservation reservation, Type type) {
        return from(reservation, type, null, null, null, null);
    }

    public static ReservationLifecycleEvent from(
            Reservation reservation,
            Type type,
            LocalDate previousDate,
            LocalTime previousStartTime,
            LocalTime previousEndTime,
            Integer previousTableNumber) {
        Customer customer = reservation.getCustomer();
        DiningTable table = reservation.getDiningTable();
        return new ReservationLifecycleEvent(
                type,
                reservation.getReservationId(),
                reservation.getReservationCode() != null
                        ? reservation.getReservationCode()
                        : "#" + reservation.getReservationId(),
                customer != null ? customer.getCustomerName() : "Guest",
                customer != null ? customer.getEmail() : null,
                customer != null && !Boolean.FALSE.equals(customer.getEmailNotificationsEnabled()),
                table != null ? table.getTableNumber() : null,
                table != null ? table.getSectionName() : null,
                reservation.getReservationDate(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getGuestCount(),
                reservation.getSpecialRequest(),
                previousDate,
                previousStartTime,
                previousEndTime,
                previousTableNumber);
    }
}
