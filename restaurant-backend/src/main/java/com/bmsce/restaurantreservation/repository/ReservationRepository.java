package com.bmsce.restaurantreservation.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.Reservation;

public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    boolean existsByCustomer(Customer customer);

    boolean existsByDiningTable(DiningTable diningTable);

    boolean existsByReservationCode(String reservationCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reservation> findForUpdateByReservationId(Integer reservationId);

    @Query("""
            select count(r) > 0 from Reservation r
            where r.diningTable.tableId = :tableId
              and r.reservationDate = :date
              and r.status <> 'CANCELLED'
              and r.startTime < :endTime and r.endTime > :startTime
              and (:excludedId is null or r.reservationId <> :excludedId)
            """)
    boolean hasOverlap(Integer tableId, LocalDate date, LocalTime startTime,
                       LocalTime endTime, Integer excludedId);
}
