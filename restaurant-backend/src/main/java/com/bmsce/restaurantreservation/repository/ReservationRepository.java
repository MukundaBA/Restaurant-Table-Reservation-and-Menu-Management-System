package com.bmsce.restaurantreservation.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bmsce.restaurantreservation.entity.Reservation;

public interface ReservationRepository extends JpaRepository<Reservation, Integer> {
}
