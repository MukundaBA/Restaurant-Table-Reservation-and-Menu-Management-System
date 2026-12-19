package com.bmsce.restaurantreservation.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.Reservation;
import com.bmsce.restaurantreservation.repository.CustomerRepository;
import com.bmsce.restaurantreservation.repository.DiningTableRepository;
import com.bmsce.restaurantreservation.repository.ReservationRepository;

@Service
@Transactional(readOnly = true)
public class ReservationService {

    private static final String CONFIRMED = "CONFIRMED";
    private static final String CANCELLED = "CANCELLED";
    private static final String CHECKED_IN = "CHECKED_IN";
    private static final String AVAILABLE = "AVAILABLE";

    private final ReservationRepository reservationRepository;
    private final CustomerRepository customerRepository;
    private final DiningTableRepository tableRepository;

    public ReservationService(ReservationRepository reservationRepository,
                              CustomerRepository customerRepository, DiningTableRepository tableRepository) {
        this.reservationRepository = reservationRepository;
        this.customerRepository = customerRepository;
        this.tableRepository = tableRepository;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reservation createReservation(Reservation reservation) {
        Assert.notNull(reservation, "Reservation is required");
        Assert.isNull(reservation.getReservationId(), "New reservations must not have an ID");
        String code = reservation.getReservationCode();
        if (code == null || code.isBlank()) {
            code = UUID.randomUUID().toString();
        } else {
            code = code.strip();
            Assert.isTrue(code.length() <= 50, "Reservation code exceeds 50 characters");
            Assert.state(!reservationRepository.existsByReservationCode(code), "Reservation code already exists");
        }

        Reservation created = new Reservation();
        applyBookingDetails(created, reservation);
        created.setReservationCode(code);
        created.setStatus(CONFIRMED);
        return reservationRepository.save(created);
    }

    public List<Reservation> getAllReservations() {
        return reservationRepository.findAll();
    }

    public List<DiningTable> getAvailableTables(LocalDate date, LocalTime startTime,
                                                LocalTime endTime, Integer guestCount) {
        LocalTime start = toSeconds(startTime, "Start time");
        LocalTime end = toSeconds(endTime, "End time");
        validateSlot(date, start, end, guestCount);
        return reservationRepository.findAvailableTables(date, start, end, guestCount, AVAILABLE);
    }

    public Reservation getReservationById(Integer reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new NoSuchElementException("Reservation not found with ID: " + reservationId));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reservation updateReservation(Integer reservationId, Reservation reservation) {
        Assert.notNull(reservation, "Reservation is required");
        Reservation existing = lockReservation(reservationId);
        Assert.state(!CANCELLED.equals(existing.getStatus()), "Cannot update a cancelled reservation");
        applyBookingDetails(existing, reservation);
        return reservationRepository.save(existing);
    }

    @Transactional
    public Reservation cancelReservation(Integer reservationId) {
        Reservation existing = lockReservation(reservationId);
        existing.setStatus(CANCELLED);
        return reservationRepository.save(existing);
    }

    @Transactional
    public Reservation checkInCustomer(Integer reservationId) {
        Reservation existing = lockReservation(reservationId);
        Assert.state(!CANCELLED.equals(existing.getStatus()), "Cannot check in a cancelled reservation");
        existing.setStatus(CHECKED_IN);
        return reservationRepository.save(existing);
    }

    private Reservation lockReservation(Integer reservationId) {
        return reservationRepository.findForUpdateByReservationId(reservationId)
                .orElseThrow(() -> new NoSuchElementException("Reservation not found with ID: " + reservationId));
    }

    private void applyBookingDetails(Reservation target, Reservation details) {
        Assert.notNull(details.getCustomer(), "Customer is required");
        Integer customerId = details.getCustomer().getCustomerId();
        Assert.notNull(customerId, "Customer ID is required");
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new NoSuchElementException("Customer not found with ID: " + customerId));

        Assert.notNull(details.getDiningTable(), "Dining table is required");
        Integer tableId = details.getDiningTable().getTableId();
        Assert.notNull(tableId, "Dining table ID is required");
        // Serialize bookings even for an empty slot. READ_COMMITTED sees the preceding writer's commit.
        DiningTable table = tableRepository.findForUpdateByTableId(tableId)
                .orElseThrow(() -> new NoSuchElementException("Dining table not found with ID: " + tableId));
        Assert.state(AVAILABLE.equalsIgnoreCase(table.getTableStatus().strip()), "Dining table is unavailable");

        LocalDate date = details.getReservationDate();
        LocalTime start = toSeconds(details.getStartTime(), "Start time");
        LocalTime end = toSeconds(details.getEndTime(), "End time");
        Integer guests = details.getGuestCount();
        validateSlot(date, start, end, guests);
        Assert.isTrue(guests <= table.getSeatingCapacity(), "Guest count exceeds table capacity");
        Assert.state(!reservationRepository.hasOverlap(tableId, date, start, end, target.getReservationId()),
                "Table already has an overlapping reservation");

        target.setCustomer(customer);
        target.setDiningTable(table);
        target.setReservationDate(date);
        target.setStartTime(start);
        target.setEndTime(end);
        target.setGuestCount(guests);
        target.setSpecialRequest(details.getSpecialRequest());
    }

    private LocalTime toSeconds(LocalTime time, String field) {
        Assert.notNull(time, field + " is required");
        // MySQL stores both TIME columns at second precision.
        return time.withNano(0);
    }

    private void validateSlot(LocalDate date, LocalTime start, LocalTime end, Integer guests) {
        Assert.notNull(date, "Reservation date is required");
        Assert.isTrue(start.isBefore(end), "Start time must be before end time");
        Assert.isTrue(!LocalDateTime.of(date, start).isBefore(LocalDateTime.now()),
                "Reservation cannot start in the past");
        Assert.isTrue(guests != null && guests > 0, "Guest count must be positive");
    }
}
