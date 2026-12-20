package com.bmsce.restaurantreservation.seed;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import com.bmsce.restaurantreservation.RestaurantReservationApplication;
import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.Reservation;
import com.bmsce.restaurantreservation.service.CustomerService;
import com.bmsce.restaurantreservation.service.ReservationService;

// Load the beans without launching SpringApplication. Both runner calls stay inside the test rollback.
@SpringJUnitConfig(RestaurantReservationApplication.class)
@ActiveProfiles("dev")
@TestPropertySource(locations = {"classpath:application.properties", "classpath:application-dev.properties"},
        properties = "app.seed.enabled=true")
@Transactional
@EnabledIfEnvironmentVariable(named = "DB_USERNAME", matches = ".+")
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".*")
class DevelopmentDataSeederIntegrationTests {

    @Autowired
    private DevelopmentDataSeeder seeder;

    @Autowired
    private CustomerService customers;

    @Autowired
    private ReservationService reservations;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void seedsOnlyMissingRowsAndPreservesExistingContactsAcrossRuns() {
        boolean initiallyEmpty = counts().stream().allMatch(count -> count == 0);
        // Contact details may be shared. The seeder must neither replace this guest nor add another copy.
        String email = "rohan.menon@guests.example.com";
        Customer original = customers.registerCustomer(new Customer("Existing guest", "9876543210", email, "Keep me"));
        int existingContacts = contactCount(email);

        seeder.run(new DefaultApplicationArguments());
        List<Integer> firstRun = counts();
        // An occupied slot or a user-edited booking in an existing database must be respected.
        if (initiallyEmpty) {
            assertThat(firstRun).containsExactly(5, 15, 10, 10, 8);
            verifyNewBookings();
        }

        seeder.run(new DefaultApplicationArguments());
        assertThat(counts()).isEqualTo(firstRun);
        assertThat(contactCount(email)).isEqualTo(existingContacts);
        assertThat(jdbc.queryForMap("select * from customers where customer_id = ?", original.getCustomerId()))
                .containsEntry("customer_name", "Existing guest")
                .containsEntry("notes", "Keep me");
    }

    private void verifyNewBookings() {
        List<Reservation> bookings = reservations.getAllReservations();
        assertThat(bookings).extracting(Reservation::getStatus).contains("CONFIRMED", "CHECKED_IN", "CANCELLED");
        for (Reservation booking : bookings) {
            DiningTable table = booking.getDiningTable();
            assertThat(booking.getReservationDate()).isAfter(LocalDate.now());
            assertThat(booking.getStartTime()).isBefore(booking.getEndTime());
            assertThat(booking.getGuestCount()).isBetween(1, table.getSeatingCapacity());
            var available = reservations.getAvailableTables(booking.getReservationDate(), booking.getStartTime(),
                    booking.getEndTime(), booking.getGuestCount());
            boolean released = available.stream().anyMatch(t -> t.getTableId().equals(table.getTableId()));
            assertThat(released).as(booking.getReservationCode()).isEqualTo("CANCELLED".equals(booking.getStatus()));
        }
    }

    private int contactCount(String email) {
        return jdbc.queryForObject("select count(*) from customers where email = ?", Integer.class, email);
    }

    private List<Integer> counts() {
        return List.of("menu_categories", "menu_items", "dining_tables", "customers", "reservations").stream()
                .map(table -> jdbc.queryForObject("select count(*) from " + table, Integer.class))
                .toList();
    }
}
