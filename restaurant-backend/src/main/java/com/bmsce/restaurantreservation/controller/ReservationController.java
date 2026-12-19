package com.bmsce.restaurantreservation.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.Reservation;
import com.bmsce.restaurantreservation.exception.InvalidRequestException;
import com.bmsce.restaurantreservation.service.ReservationService;

@CrossOrigin(origins = "http://localhost:4200")
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    public ResponseEntity<Reservation> createReservation(@Valid @RequestBody Reservation reservation) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationService.createReservation(reservation));
    }

    @GetMapping
    public ResponseEntity<List<Reservation>> getAllReservations() {
        return ResponseEntity.ok(reservationService.getAllReservations());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Reservation> getReservationById(@PathVariable @Positive Integer id) {
        return ResponseEntity.ok(reservationService.getReservationById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Reservation> updateReservation(
            @PathVariable @Positive Integer id, @Valid @RequestBody Reservation reservation) {
        if (reservation.getReservationId() != null && !id.equals(reservation.getReservationId())) {
            throw new InvalidRequestException("reservationId", "The request body ID must match the URL ID");
        }
        return ResponseEntity.ok(reservationService.updateReservation(id, reservation));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReservation(@PathVariable @Positive Integer id) {
        // Keep the reservation record and release the time slot.
        reservationService.cancelReservation(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Reservation> cancelReservation(@PathVariable @Positive Integer id) {
        return ResponseEntity.ok(reservationService.cancelReservation(id));
    }

    @PostMapping("/{id}/check-in")
    public ResponseEntity<Reservation> checkInCustomer(@PathVariable @Positive Integer id) {
        return ResponseEntity.ok(reservationService.checkInCustomer(id));
    }

    @GetMapping("/availability")
    public ResponseEntity<List<DiningTable>> getAvailableTables(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reservationDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
            @RequestParam @Positive(message = "Guest count must be positive") Integer guestCount) {
        return ResponseEntity.ok(reservationService.getAvailableTables(
                reservationDate, startTime, endTime, guestCount));
    }
}
