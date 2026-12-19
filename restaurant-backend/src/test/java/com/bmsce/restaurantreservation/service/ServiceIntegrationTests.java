package com.bmsce.restaurantreservation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.MenuCategory;
import com.bmsce.restaurantreservation.entity.MenuItem;

@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named = "DB_USERNAME", matches = ".+")
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".*")
class ServiceIntegrationTests {

    @Autowired
    private MenuCategoryService categories;

    @Autowired
    private MenuItemService items;

    @Autowired
    private DiningTableService tables;

    @Autowired
    private CustomerService customers;

    @Autowired
    private EntityManager entityManager;

    @Test
    void createsReadsUpdatesAndDeletesCategory() {
        MenuCategory category = createCategory();
        Integer id = category.getCategoryId();
        assertThat(categories.getAllMenuCategories()).extracting(MenuCategory::getCategoryId).contains(id);
        categories.updateMenuCategory(id, new MenuCategory(category.getCategoryName(), "New description", false));
        reload();
        MenuCategory updated = categories.getMenuCategoryById(id);
        assertThat(updated.getDescription()).isEqualTo("New description");
        assertThat(updated.getActive()).isFalse();
        categories.deleteMenuCategory(id);
        reload();
        assertThatThrownBy(() -> categories.getMenuCategoryById(id)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void rejectsDuplicateCategoryIgnoringCaseAndSurroundingSpaces() {
        MenuCategory category = createCategory();
        String duplicate = "  " + category.getCategoryName().toUpperCase() + " ";
        assertThatIllegalStateException().isThrownBy(() ->
                categories.createMenuCategory(new MenuCategory(duplicate, null, true)));
    }

    @Test
    void rejectsRenamingToAnExistingCategory() {
        MenuCategory first = createCategory();
        MenuCategory second = createCategory();
        assertThatIllegalStateException().isThrownBy(() -> categories.updateMenuCategory(
                second.getCategoryId(), new MenuCategory(first.getCategoryName(), null, true)));
    }

    @Test
    void createsReadsReassignsAndDeletesItem() {
        MenuCategory original = createCategory();
        MenuCategory replacement = createCategory();
        Integer id = items.createMenuItem(item(original)).getItemId();
        reload();
        assertThat(items.getMenuItemById(id).getCategory().getCategoryId()).isEqualTo(original.getCategoryId());
        assertThat(items.getAllMenuItems()).extracting(MenuItem::getItemId).contains(id);
        MenuItem edit = item(replacement);
        edit.setPrice(new BigDecimal("45.50"));
        items.updateMenuItem(id, edit);
        reload();
        MenuItem updated = items.getMenuItemById(id);
        assertThat(updated.getPrice()).isEqualByComparingTo("45.50");
        assertThat(updated.getCategory().getCategoryId()).isEqualTo(replacement.getCategoryId());
        items.deleteMenuItem(id);
        reload();
        assertThatThrownBy(() -> items.getMenuItemById(id)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void rejectsUnknownItemCategory() {
        MenuCategory missing = new MenuCategory();
        missing.setCategoryId(-1);
        assertThatThrownBy(() -> items.createMenuItem(item(missing)))
                .isInstanceOf(NoSuchElementException.class).hasMessageContaining("Category");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "0", "0.001", "100000000.00"})
    void rejectsInvalidPrices(String price) {
        MenuItem item = item(createCategory());
        item.setPrice(new BigDecimal(price));
        assertThatIllegalArgumentException().isThrownBy(() -> items.createMenuItem(item));
    }

    @Test
    void rejectsBlankItemNameAndMissingAvailability() {
        MenuItem item = item(createCategory());
        item.setItemName("  ");
        assertThatIllegalArgumentException().isThrownBy(() -> items.createMenuItem(item));
        item.setItemName("Soup");
        item.setAvailabilityStatus(null);
        assertThatIllegalArgumentException().isThrownBy(() -> items.createMenuItem(item));
    }

    @Test
    void protectsCategoryReferencedByItem() {
        MenuCategory category = createCategory();
        items.createMenuItem(item(category));
        assertThatIllegalStateException().isThrownBy(() -> categories.deleteMenuCategory(category.getCategoryId()));
    }

    @Test
    void createsReadsUpdatesAndDeletesTable() {
        int number = nextTableNumber();
        Integer id = tables.createDiningTable(new DiningTable(number, 2, "Patio", "AVAILABLE")).getTableId();
        assertThat(tables.getAllDiningTables()).extracting(DiningTable::getTableId).contains(id);
        tables.updateDiningTable(id, new DiningTable(number, 4, "Terrace", "AVAILABLE"));
        reload();
        assertThat(tables.getDiningTableById(id).getSeatingCapacity()).isEqualTo(4);
        tables.deleteDiningTable(id);
        reload();
        assertThatThrownBy(() -> tables.getDiningTableById(id)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void rejectsDuplicateTableNumbersOnCreateAndUpdate() {
        int number = nextTableNumber();
        tables.createDiningTable(new DiningTable(number, 2, "Patio", "AVAILABLE"));
        DiningTable other = tables.createDiningTable(new DiningTable(number + 1, 2, "Patio", "AVAILABLE"));
        DiningTable duplicate = new DiningTable(number, 4, "Terrace", "AVAILABLE");
        assertThatIllegalStateException().isThrownBy(() -> tables.createDiningTable(duplicate));
        assertThatIllegalStateException().isThrownBy(() -> tables.updateDiningTable(other.getTableId(), duplicate));
    }

    @ParameterizedTest
    @CsvSource({"0,Patio", "-1,Patio", "2,' '"})
    void rejectsInvalidCapacityOrSection(int capacity, String section) {
        DiningTable table = new DiningTable(nextTableNumber(), capacity, section, "AVAILABLE");
        assertThatIllegalArgumentException().isThrownBy(() -> tables.createDiningTable(table));
    }

    @Test
    void registersReadsUpdatesAndDeletesCustomerWithSharedContactDetails() {
        Customer customer = customers.registerCustomer(new Customer("Test", "9876543210", "a@example.org", null));
        Integer id = customer.getCustomerId();
        Customer other = customers.registerCustomer(new Customer("Other", "9876543210", "a@example.org", null));
        assertThat(customers.getAllCustomers()).extracting(Customer::getCustomerId)
                .contains(id, other.getCustomerId());
        customers.updateCustomer(id, new Customer("Updated", "+91 98765 43210", null, "Window seat"));
        reload();
        assertThat(customers.getCustomerById(id).getCustomerName()).isEqualTo("Updated");
        customers.deleteCustomer(id);
        reload();
        assertThatThrownBy(() -> customers.getCustomerById(id)).isInstanceOf(NoSuchElementException.class);
    }

    @ParameterizedTest
    @CsvSource({"' ',9876543210,a@example.org", "Test,,a@example.org", "Test,123,a@example.org",
            "Test,9876abcd01,a@example.org", "Test,9876543210,bad-email", "Test,9876543210,a@.org",
            "Test,9876543210,a..b@example.org", "Test,9876543210,a@-example.org"})
    void rejectsInvalidCustomerDetails(String name, String phone, String email) {
        Customer customer = new Customer(name, phone, email, null);
        assertThatIllegalArgumentException().isThrownBy(() -> customers.registerCustomer(customer));
    }

    private MenuCategory createCategory() {
        return categories.createMenuCategory(new MenuCategory("Category " + UUID.randomUUID(), null, true));
    }

    private MenuItem item(MenuCategory category) {
        return new MenuItem("Soup", null, category, new BigDecimal("50.00"), null, "AVAILABLE");
    }

    private int nextTableNumber() {
        return tables.getAllDiningTables().stream().mapToInt(DiningTable::getTableNumber).max().orElse(0) + 1;
    }

    private void reload() {
        entityManager.flush();
        entityManager.clear();
    }
}
