package com.bmsce.restaurantreservation.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import java.util.function.Function;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.MenuCategory;
import com.bmsce.restaurantreservation.entity.MenuItem;
import com.bmsce.restaurantreservation.entity.Reservation;

@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named = "DB_USERNAME", matches = ".+")
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".*")
class RepositoryIntegrationTests {

    @Autowired
    private MenuCategoryRepository categories;

    @Autowired
    private MenuItemRepository items;

    @Autowired
    private DiningTableRepository tables;

    @Autowired
    private CustomerRepository customers;

    @Autowired
    private ReservationRepository reservations;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesAndRetrievesMenuItemWithItsCategory() {
        MenuCategory category = saveAndReload(categories,
                new MenuCategory("Test category", null, true), MenuCategory::getCategoryId);
        assertThat(category.getCategoryName()).isEqualTo("Test category");

        MenuItem item = saveAndReload(items, newItem(category), MenuItem::getItemId);
        assertThat(item.getCategory().getCategoryId()).isEqualTo(category.getCategoryId());
        assertThat(item.getPrice()).isEqualByComparingTo("125.50");

        deleteAndVerify(items, item.getItemId());
        deleteAndVerify(categories, category.getCategoryId());
    }

    @Test
    void savesAndRetrievesReservationWithItsCustomerAndTable() {
        Customer customer = saveAndReload(customers, newCustomer(), Customer::getCustomerId);
        assertThat(customer.getCustomerName()).isEqualTo("Test customer");

        DiningTable table = saveAndReload(tables, newTable(), DiningTable::getTableId);
        assertThat(table.getSeatingCapacity()).isEqualTo(4);

        Reservation reservation = saveAndReload(reservations,
                newReservation(customer, table), Reservation::getReservationId);
        assertThat(reservation.getCustomer().getCustomerId()).isEqualTo(customer.getCustomerId());
        assertThat(reservation.getDiningTable().getTableId()).isEqualTo(table.getTableId());
        assertThat(reservation.getGuestCount()).isEqualTo(2);

        deleteAndVerify(reservations, reservation.getReservationId());
        deleteAndVerify(customers, customer.getCustomerId());
        deleteAndVerify(tables, table.getTableId());
    }

    @Test
    void rejectsDeletingCategoryUsedByMenuItem() {
        MenuCategory category = categories.save(new MenuCategory("Test category", null, true));
        items.save(newItem(category));
        assertDeleteRestricted(categories, category.getCategoryId());
    }

    @Test
    void rejectsDeletingCustomerWithReservation() {
        Reservation reservation = saveReservation();
        assertDeleteRestricted(customers, reservation.getCustomer().getCustomerId());
    }

    @Test
    void rejectsDeletingTableWithReservation() {
        Reservation reservation = saveReservation();
        assertDeleteRestricted(tables, reservation.getDiningTable().getTableId());
    }

    private <T> T saveAndReload(JpaRepository<T, Integer> repository, T entity,
                                Function<T, Integer> getId) {
        long initialCount = repository.count();
        T saved = repository.save(entity);
        repository.flush();
        Integer id = getId.apply(saved);
        assertThat(id).isPositive();

        // Force findById to read from MySQL instead of the persistence context.
        entityManager.clear();
        T reloaded = repository.findById(id).orElseThrow();
        assertThat(repository.existsById(id)).isTrue();
        assertThat(repository.findAll()).extracting(getId).contains(id);
        assertThat(repository.count()).isEqualTo(initialCount + 1);
        return reloaded;
    }

    private void deleteAndVerify(JpaRepository<?, Integer> repository, Integer id) {
        repository.deleteById(id);
        repository.flush();
        entityManager.clear();
        assertThat(repository.existsById(id)).isFalse();
        assertThat(repository.findById(id)).isEmpty();
    }

    private void assertDeleteRestricted(JpaRepository<?, Integer> repository, Integer id) {
        entityManager.flush();
        entityManager.clear();
        assertThatThrownBy(() -> {
            repository.deleteById(id);
            repository.flush();
        }).isInstanceOf(DataIntegrityViolationException.class)
          .hasRootCauseInstanceOf(SQLIntegrityConstraintViolationException.class);
    }

    private MenuItem newItem(MenuCategory category) {
        return new MenuItem("Test item", null, category, new BigDecimal("125.50"), null, "AVAILABLE");
    }

    private Customer newCustomer() {
        return new Customer("Test customer", "0000000000", null, null);
    }

    private DiningTable newTable() {
        int nextNumber = tables.findAll().stream()
                .mapToInt(DiningTable::getTableNumber).max().orElse(0) + 1;
        return new DiningTable(nextNumber, 4, "Test section", "AVAILABLE");
    }

    private Reservation newReservation(Customer customer, DiningTable table) {
        return new Reservation(UUID.randomUUID().toString(), customer, table,
                LocalDate.now().plusDays(1), LocalTime.of(18, 0), LocalTime.of(19, 0),
                2, "CONFIRMED", null);
    }

    private Reservation saveReservation() {
        return reservations.save(newReservation(customers.save(newCustomer()), tables.save(newTable())));
    }
}
