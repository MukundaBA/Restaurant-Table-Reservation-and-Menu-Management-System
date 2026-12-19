package com.bmsce.restaurantreservation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.NoSuchElementException;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.Reservation;

@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named = "DB_USERNAME", matches = ".+")
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".*")
class ReservationServiceIntegrationTests {

    @Autowired
    private ReservationService reservations;

    @Autowired
    private CustomerService customers;

    @Autowired
    private DiningTableService tables;

    @Autowired
    private EntityManager entityManager;

    private Customer customer;
    private DiningTable table;
    private final LocalDate date = LocalDate.now().plusDays(2);

    @BeforeEach
    void setUp() {
        customer = customers.registerCustomer(new Customer("Test guest", "9876543210", null, null));
        int number = tables.getAllDiningTables().stream().mapToInt(DiningTable::getTableNumber).max().orElse(0) + 1;
        table = tables.createDiningTable(new DiningTable(number, 4, "Patio", "AVAILABLE"));
    }

    @Test
    void createsReadsAndUpdatesWithoutConflictingWithItself() {
        Reservation created = reservations.createReservation(booking(18, 20));
        Integer id = created.getReservationId();
        String originalCode = created.getReservationCode();
        assertThat(originalCode).isNotBlank();
        assertThat(created.getStatus()).isEqualTo("CONFIRMED");
        assertThat(reservations.getAllReservations()).extracting(Reservation::getReservationId).contains(id);

        Reservation edit = booking(19, 21);
        edit.setGuestCount(4);
        edit.setSpecialRequest("Window seat");
        edit.setStatus("CANCELLED");
        edit.setReservationCode("replacement");
        reservations.updateReservation(id, edit);
        Reservation updated = reload(id);
        assertThat(updated.getReservationCode()).isEqualTo(originalCode);
        assertThat(updated.getStatus()).isEqualTo("CONFIRMED");
        assertThat(updated.getStartTime()).isEqualTo(LocalTime.of(19, 0));
        assertThat(updated.getEndTime()).isEqualTo(LocalTime.of(21, 0));
        assertThat(updated.getGuestCount()).isEqualTo(4);
        assertThat(updated.getSpecialRequest()).isEqualTo("Window seat");
    }

    @Test
    void rejectsDuplicateCodeEvenForDifferentTimes() {
        Reservation first = reservations.createReservation(booking(18, 19));
        Reservation second = booking(20, 21);
        second.setReservationCode(first.getReservationCode());
        assertThatIllegalStateException().isThrownBy(() -> reservations.createReservation(second))
                .withMessageContaining("code");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {-1, 0, 5})
    void rejectsInvalidGuestCount(Integer count) {
        Reservation request = booking(18, 19);
        request.setGuestCount(count);
        assertThatIllegalArgumentException().isThrownBy(() -> reservations.createReservation(request))
                .withMessageContaining("Guest count");
    }

    @Test
    void usesStoredCapacityInsteadOfSubmittedCapacity() {
        DiningTable reference = new DiningTable();
        reference.setTableId(table.getTableId());
        reference.setSeatingCapacity(99);
        Reservation request = booking(18, 19);
        request.setDiningTable(reference);
        request.setGuestCount(5);
        assertThatIllegalArgumentException().isThrownBy(() -> reservations.createReservation(request))
                .withMessageContaining("capacity");
    }

    @Test
    void rejectsUnknownCustomer() {
        Customer missing = new Customer();
        missing.setCustomerId(-1);
        Reservation request = booking(18, 19);
        request.setCustomer(missing);
        assertThatThrownBy(() -> reservations.createReservation(request))
                .isInstanceOf(NoSuchElementException.class).hasMessageContaining("Customer");
    }

    @Test
    void rejectsUnknownTable() {
        DiningTable missing = new DiningTable();
        missing.setTableId(-1);
        Reservation request = booking(18, 19);
        request.setDiningTable(missing);
        assertThatThrownBy(() -> reservations.createReservation(request))
                .isInstanceOf(NoSuchElementException.class).hasMessageContaining("Dining table");
    }

    @Test
    void rejectsPastAndMissingDate() {
        Reservation request = booking(18, 19);
        request.setReservationDate(LocalDate.now().minusDays(1));
        assertThatIllegalArgumentException().isThrownBy(() -> reservations.createReservation(request))
                .withMessageContaining("past");
        request.setReservationDate(null);
        assertThatIllegalArgumentException().isThrownBy(() -> reservations.createReservation(request))
                .withMessageContaining("date");
    }

    @ParameterizedTest
    @CsvSource({"18,18", "19,18", ",19", "18,"})
    void requiresBothTimesInOrder(Integer start, Integer end) {
        Reservation request = booking(18, 19);
        request.setStartTime(start == null ? null : LocalTime.of(start, 0));
        request.setEndTime(end == null ? null : LocalTime.of(end, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> reservations.createReservation(request));
    }

    @ParameterizedTest
    @CsvSource({"17,19", "19,21", "18,20", "17,21", "18,19", "19,20"})
    void rejectsOverlappingIntervals(int start, int end) {
        reservations.createReservation(booking(18, 20));
        assertThatIllegalStateException().isThrownBy(() -> reservations.createReservation(booking(start, end)))
                .withMessageContaining("overlapping");
    }

    @Test
    void acceptsAdjacentSlotsAndSameTimeOnAnotherDateOrTable() {
        reservations.createReservation(booking(18, 20));
        reservations.createReservation(booking(17, 18));
        reservations.createReservation(booking(20, 21));
        Reservation tomorrow = booking(18, 20);
        tomorrow.setReservationDate(date.plusDays(1));
        reservations.createReservation(tomorrow);
        DiningTable other = tables.createDiningTable(
                new DiningTable(table.getTableNumber() + 1, 4, "Patio", "AVAILABLE"));
        Reservation elsewhere = booking(18, 20);
        elsewhere.setDiningTable(other);
        reservations.createReservation(elsewhere);
        entityManager.flush();
    }

    @Test
    void failedRescheduleLeavesOriginalSlotAndGuestCountIntact() {
        Reservation first = reservations.createReservation(booking(17, 18));
        reservations.createReservation(booking(19, 20));
        Reservation edit = booking(18, 20);
        edit.setGuestCount(4);
        assertThatIllegalStateException().isThrownBy(() ->
                reservations.updateReservation(first.getReservationId(), edit)).withMessageContaining("overlapping");
        Reservation unchanged = reload(first.getReservationId());
        assertThat(unchanged.getStartTime()).isEqualTo(LocalTime.of(17, 0));
        assertThat(unchanged.getGuestCount()).isEqualTo(2);
    }

    @Test
    void cancellationRetainsRecordAndReleasesSlot() {
        Integer id = reservations.createReservation(booking(18, 20)).getReservationId();
        reservations.cancelReservation(id);
        assertThat(reload(id).getStatus()).isEqualTo("CANCELLED");
        assertThat(reservations.createReservation(booking(18, 20)).getReservationId()).isNotEqualTo(id);
    }

    @Test
    void checksInConfirmedGuestAndKeepsTableReserved() {
        Integer id = reservations.createReservation(booking(18, 20)).getReservationId();
        reservations.checkInCustomer(id);
        assertThat(reload(id).getStatus()).isEqualTo("CHECKED_IN");
        assertThatIllegalStateException().isThrownBy(() -> reservations.createReservation(booking(18, 19)));
    }

    @Test
    void rejectsCheckInOfCancelledReservation() {
        Integer id = reservations.createReservation(booking(18, 20)).getReservationId();
        reservations.cancelReservation(id);
        assertThatIllegalStateException().isThrownBy(() -> reservations.checkInCustomer(id))
                .withMessageContaining("cancelled");
        assertThat(reload(id).getStatus()).isEqualTo("CANCELLED");
    }

    @Test
    void cannotReactivateCancelledReservationThroughUpdate() {
        Integer id = reservations.createReservation(booking(18, 20)).getReservationId();
        reservations.cancelReservation(id);
        Reservation edit = booking(19, 21);
        edit.setStatus("CONFIRMED");
        assertThatIllegalStateException().isThrownBy(() -> reservations.updateReservation(id, edit))
                .withMessageContaining("cancelled");
        assertThat(reload(id).getStatus()).isEqualTo("CANCELLED");
    }

    @Test
    void protectsCustomerAndTableEvenAfterCancellation() {
        Integer id = reservations.createReservation(booking(18, 20)).getReservationId();
        reservations.cancelReservation(id);
        assertThatIllegalStateException().isThrownBy(() -> customers.deleteCustomer(customer.getCustomerId()));
        assertThatIllegalStateException().isThrownBy(() -> tables.deleteDiningTable(table.getTableId()));
    }

    private Reservation booking(int start, int end) {
        return new Reservation(null, customer, table, date, LocalTime.of(start, 0), LocalTime.of(end, 0),
                2, null, null);
    }

    private Reservation reload(Integer id) {
        entityManager.flush();
        entityManager.clear();
        return reservations.getReservationById(id);
    }
}
