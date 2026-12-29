package com.bmsce.restaurantreservation.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.Reservation;
import com.bmsce.restaurantreservation.event.ReservationLifecycleEvent;
import com.bmsce.restaurantreservation.exception.InvalidRequestException;
import com.bmsce.restaurantreservation.exception.ResourceConflictException;
import com.bmsce.restaurantreservation.exception.ResourceNotFoundException;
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
    private final ApplicationEventPublisher eventPublisher;

    public ReservationService(ReservationRepository reservationRepository,
                              CustomerRepository customerRepository,
                              DiningTableRepository tableRepository,
                              ApplicationEventPublisher eventPublisher) {
        this.reservationRepository = reservationRepository;
        this.customerRepository = customerRepository;
        this.tableRepository = tableRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reservation createReservation(Reservation reservation) {
        Assert.notNull(reservation, "Reservation is required");
        if (reservation.getReservationId() != null) {
            throw new InvalidRequestException("reservationId", "New reservations must not have an ID");
        }
        String code = reservation.getReservationCode();
        if (code == null || code.isBlank()) {
            code = UUID.randomUUID().toString();
        } else {
            code = code.strip();
            Assert.isTrue(code.length() <= 50, "Reservation code exceeds 50 characters");
            if (reservationRepository.existsByReservationCode(code)) {
                throw new ResourceConflictException("Reservation code already exists");
            }
        }

        Reservation created = new Reservation();
        applyBookingDetails(created, reservation);
        created.setReservationCode(code);
        created.setStatus(CONFIRMED);
        Reservation saved = reservationRepository.save(created);
        eventPublisher.publishEvent(
                ReservationLifecycleEvent.from(saved, ReservationLifecycleEvent.Type.CREATED));
        return saved;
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
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", reservationId));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reservation updateReservation(Integer reservationId, Reservation reservation) {
        Assert.notNull(reservation, "Reservation is required");
        Reservation existing = lockReservation(reservationId);
        if (CANCELLED.equals(existing.getStatus())) {
            throw new ResourceConflictException("Cannot update a cancelled reservation");
        }
        LocalDate previousDate = existing.getReservationDate();
        LocalTime previousStart = existing.getStartTime();
        LocalTime previousEnd = existing.getEndTime();
        Integer previousTableNumber = existing.getDiningTable() != null
                ? existing.getDiningTable().getTableNumber()
                : null;

        applyBookingDetails(existing, reservation);

        // Reset reminder status if the booking date or start time changed.
        boolean slotStartChanged = !previousDate.equals(existing.getReservationDate())
                || !previousStart.equals(existing.getStartTime());
        if (slotStartChanged) {
            existing.setReminderSentAt(null);
        }

        Reservation saved = reservationRepository.save(existing);
        eventPublisher.publishEvent(ReservationLifecycleEvent.from(
                saved,
                ReservationLifecycleEvent.Type.UPDATED,
                previousDate,
                previousStart,
                previousEnd,
                previousTableNumber));
        return saved;
    }

    @Transactional
    public Reservation cancelReservation(Integer reservationId) {
        Reservation existing = lockReservation(reservationId);
        boolean wasCancelled = CANCELLED.equals(existing.getStatus());
        existing.setStatus(CANCELLED);
        Reservation saved = reservationRepository.save(existing);
        if (!wasCancelled) {
            eventPublisher.publishEvent(
                    ReservationLifecycleEvent.from(saved, ReservationLifecycleEvent.Type.CANCELLED));
        }
        return saved;
    }

    @Transactional
    public Reservation checkInCustomer(Integer reservationId) {
        Reservation existing = lockReservation(reservationId);
        if (CANCELLED.equals(existing.getStatus())) {
            throw new ResourceConflictException("Cannot check in a cancelled reservation");
        }
        boolean wasCheckedIn = CHECKED_IN.equals(existing.getStatus());
        existing.setStatus(CHECKED_IN);
        Reservation saved = reservationRepository.save(existing);
        if (!wasCheckedIn) {
            eventPublisher.publishEvent(
                    ReservationLifecycleEvent.from(saved, ReservationLifecycleEvent.Type.CHECKED_IN));
        }
        return saved;
    }

    private Reservation lockReservation(Integer reservationId) {
        return reservationRepository.findForUpdateByReservationId(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", reservationId));
    }

    private void applyBookingDetails(Reservation target, Reservation details) {
        Assert.notNull(details.getCustomer(), "Customer is required");
        Integer customerId = details.getCustomer().getCustomerId();
        if (customerId == null) {
            throw new InvalidRequestException("customer.customerId", "Customer ID is required");
        }
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));

        Assert.notNull(details.getDiningTable(), "Dining table is required");
        Integer tableId = details.getDiningTable().getTableId();
        if (tableId == null) {
            throw new InvalidRequestException("diningTable.tableId", "Dining table ID is required");
        }
        // Serialize bookings even for an empty slot. READ_COMMITTED sees the preceding writer's commit.
        DiningTable table = tableRepository.findForUpdateByTableId(tableId)
                .orElseThrow(() -> new ResourceNotFoundException("Dining table", tableId));
        if (!AVAILABLE.equalsIgnoreCase(table.getTableStatus().strip())) {
            throw new ResourceConflictException("Dining table is unavailable");
        }

        LocalDate date = details.getReservationDate();
        LocalTime start = toSeconds(details.getStartTime(), "Start time");
        LocalTime end = toSeconds(details.getEndTime(), "End time");
        Integer guests = details.getGuestCount();
        validateSlot(date, start, end, guests);
        if (guests > table.getSeatingCapacity()) {
            throw new InvalidRequestException("guestCount", "Guest count exceeds table capacity");
        }
        if (reservationRepository.hasOverlap(tableId, date, start, end, target.getReservationId())) {
            throw new ResourceConflictException("Table already has an overlapping reservation");
        }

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
        if (!start.isBefore(end)) {
            throw new InvalidRequestException("endTime", "Start time must be before end time");
        }
        if (LocalDateTime.of(date, start).isBefore(LocalDateTime.now())) {
            throw new InvalidRequestException("reservationDate", "Reservation cannot start in the past");
        }
        if (guests == null || guests <= 0) {
            throw new InvalidRequestException("guestCount", "Guest count must be positive");
        }
    }
}
