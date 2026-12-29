package com.bmsce.restaurantreservation.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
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

    String ACTIVE_OVERLAP = """
            from Reservation r
            where r.reservationDate = :date
              and r.status <> 'CANCELLED'
              and r.startTime < :endTime and r.endTime > :startTime
            """;

    @Query("select count(r) > 0 " + ACTIVE_OVERLAP + """
              and r.diningTable.tableId = :tableId
              and (:excludedId is null or r.reservationId <> :excludedId)
            """)
    boolean hasOverlap(Integer tableId, LocalDate date, LocalTime startTime,
                       LocalTime endTime, Integer excludedId);

    @Query("""
            select t from DiningTable t
            where upper(trim(t.tableStatus)) = :tableStatus
              and t.seatingCapacity >= :guestCount
              and not exists (select r.reservationId
            """ + ACTIVE_OVERLAP + " and r.diningTable = t) order by t.tableNumber")
    List<DiningTable> findAvailableTables(LocalDate date, LocalTime startTime, LocalTime endTime,
                                          Integer guestCount, String tableStatus);

    @Query("""
            select r from Reservation r
            where r.status = 'CONFIRMED'
              and r.reminderSentAt is null
              and r.customer.emailNotificationsEnabled = true
              and r.customer.email is not null
              and trim(r.customer.email) <> ''
              and r.reservationDate between :startDate and :endDate
            """)
    List<Reservation> findPendingReminderCandidates(LocalDate startDate, LocalDate endDate);
}
