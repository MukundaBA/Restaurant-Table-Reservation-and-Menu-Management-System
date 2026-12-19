package com.bmsce.restaurantreservation.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.Reservation;
import com.bmsce.restaurantreservation.repository.ReservationRepository;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DB_USERNAME", matches = ".+")
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".*")
class ReservationConcurrencyTests {

    @Autowired
    private CustomerService customers;

    @Autowired
    private DiningTableService tables;

    @Autowired
    private ReservationService reservations;

    @Autowired
    private ReservationRepository reservationRepository;

    private final ConcurrentLinkedQueue<Integer> createdIds = new ConcurrentLinkedQueue<>();
    private Customer customer;
    private DiningTable table;

    @Test
    void onlyOneConcurrentBookingSucceedsForTheSameSlot() throws Exception {
        int number = tables.getAllDiningTables().stream().mapToInt(DiningTable::getTableNumber).max().orElse(0) + 1;
        table = tables.createDiningTable(new DiningTable(number, 4, "Concurrency test", "AVAILABLE"));
        customer = customers.registerCustomer(new Customer("Concurrency test", "9876543210", null, null));
        LocalDate date = LocalDate.now().plusDays(2);
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<Boolean> attempt = () -> {
            Reservation request = new Reservation(null, customer, table, date,
                    LocalTime.of(18, 0), LocalTime.of(19, 0), 2, null, null);
            start.await(10, TimeUnit.SECONDS);
            try {
                Reservation saved = reservations.createReservation(request);
                createdIds.add(saved.getReservationId());
                return true;
            } catch (IllegalStateException conflict) {
                assertThat(conflict).hasMessageContaining("overlapping");
                return false;
            }
        };

        try (var workers = Executors.newFixedThreadPool(2)) {
            var results = workers.invokeAll(List.of(attempt, attempt));
            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(true, false);
        }
        assertThat(createdIds).hasSize(1);
        assertThat(reservations.getReservationById(createdIds.element()).getStatus()).isEqualTo("CONFIRMED");
    }

    // Each worker commits independently, so a test-thread rollback would not clean up these rows.
    @AfterEach
    void removeTestRows() {
        reservationRepository.deleteAllById(createdIds);
        if (customer != null) {
            customers.deleteCustomer(customer.getCustomerId());
        }
        if (table != null) {
            tables.deleteDiningTable(table.getTableId());
        }
    }
}
