package com.bmsce.restaurantreservation.seed;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.MenuCategory;
import com.bmsce.restaurantreservation.entity.MenuItem;
import com.bmsce.restaurantreservation.entity.Reservation;
import com.bmsce.restaurantreservation.repository.CustomerRepository;
import com.bmsce.restaurantreservation.repository.DiningTableRepository;
import com.bmsce.restaurantreservation.repository.MenuCategoryRepository;
import com.bmsce.restaurantreservation.repository.MenuItemRepository;
import com.bmsce.restaurantreservation.repository.ReservationRepository;
import com.bmsce.restaurantreservation.service.CustomerService;
import com.bmsce.restaurantreservation.service.DiningTableService;
import com.bmsce.restaurantreservation.service.MenuCategoryService;
import com.bmsce.restaurantreservation.service.MenuItemService;
import com.bmsce.restaurantreservation.service.ReservationService;

@Component
@Profile("dev & !demo & !prod")
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DevelopmentDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevelopmentDataSeeder.class);

    private final MenuCategoryRepository categories;
    private final MenuItemRepository items;
    private final DiningTableRepository tables;
    private final CustomerRepository customers;
    private final ReservationRepository reservations;
    private final MenuCategoryService categoryService;
    private final MenuItemService itemService;
    private final DiningTableService tableService;
    private final CustomerService customerService;
    private final ReservationService reservationService;

    public DevelopmentDataSeeder(MenuCategoryRepository categories, MenuItemRepository items,
                                 DiningTableRepository tables, CustomerRepository customers,
                                 ReservationRepository reservations, MenuCategoryService categoryService,
                                 MenuItemService itemService, DiningTableService tableService,
                                 CustomerService customerService, ReservationService reservationService) {
        this.categories = categories;
        this.items = items;
        this.tables = tables;
        this.customers = customers;
        this.reservations = reservations;
        this.categoryService = categoryService;
        this.itemService = itemService;
        this.tableService = tableService;
        this.customerService = customerService;
        this.reservationService = reservationService;
    }

    @Override
    // Category names, item names and customer emails have no unique index.
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void run(ApplicationArguments args) {
        seedMenu();
        seedTables();
        seedGuestsAndBookings(LocalDate.now());
        log.info("Finished checking development sample data");
    }

    private void seedMenu() {
        MenuCategory starters = category("Small Plates", "Snacks and starters to share before the main course.");
        item(starters, "Paneer Tikka", "Charred cottage cheese, peppers and onions with mint chutney.",
                275, "Vegetarian", "AVAILABLE");
        item(starters, "Crispy Okra", "Rice flour crusted okra with lime and chaat masala.",
                185, "Vegan", "AVAILABLE");
        item(starters, "Chicken Ghee Roast", "Boneless chicken tossed in ghee and roasted Byadgi chilli paste.",
                345, "Non-vegetarian", "AVAILABLE");

        MenuCategory curries = category("House Curries", "Slow-cooked dals and regional curries for the table.");
        item(curries, "Dal Makhani", "Black lentils simmered overnight with tomato, butter and cream.",
                265, "Vegetarian", "AVAILABLE");
        item(curries, "Coorg Mushroom Curry", "Button mushrooms in a peppery coconut and tamarind gravy.",
                295, "Vegan", "AVAILABLE");
        item(curries, "Mangalorean Fish Curry", "Seer fish in a tangy red chilli and coconut curry.",
                425, "Pescatarian", "UNAVAILABLE");

        MenuCategory sides = category("Rice and Breads", "Biryani, rice crepes and breads from the tandoor.");
        item(sides, "Hyderabadi Chicken Biryani", "Dum-cooked basmati rice and marinated chicken with onion raita.",
                365, "Non-vegetarian", "AVAILABLE");
        item(sides, "Garlic Naan", "Tandoor-baked flatbread brushed with garlic butter and coriander.",
                85, "Vegetarian", "AVAILABLE");
        item(sides, "Neer Dosa", "Three delicate rice crepes served with fresh coconut chutney.",
                125, "Vegan", "AVAILABLE");

        MenuCategory sweets = category("Desserts", "Traditional sweets and chilled desserts made in house.");
        item(sweets, "Tender Coconut Payasam", "Young coconut, cardamom and chilled coconut milk.",
                165, "Vegan", "AVAILABLE");
        item(sweets, "Gulab Jamun", "Two warm milk dumplings in rose and saffron syrup.",
                135, "Vegetarian", "AVAILABLE");
        item(sweets, "Pistachio Kulfi", "Slow-reduced milk ice cream with roasted pistachios.",
                155, "Vegetarian, contains nuts", "UNAVAILABLE");

        MenuCategory drinks = category("Drinks", "Cold fruit drinks and freshly brewed coffee.");
        item(drinks, "Kokum Cooler", "Kokum, fresh mint and cumin topped with sparkling water.",
                115, "Vegan", "AVAILABLE");
        item(drinks, "Mango Lassi", "Alphonso mango blended with thick curd and a pinch of cardamom.",
                145, "Vegetarian", "AVAILABLE");
        item(drinks, "South Indian Filter Coffee", "Chicory coffee decoction poured with hot frothed milk.",
                75, "Vegetarian", "AVAILABLE");
    }

    private MenuCategory category(String name, String description) {
        return categories.findByCategoryNameIgnoreCase(name)
                .orElseGet(() -> categoryService.createMenuCategory(new MenuCategory(name, description, true)));
    }

    private void item(MenuCategory category, String name, String description, int price, String label, String status) {
        if (!items.existsByCategoryAndItemNameIgnoreCase(category, name)) {
            itemService.createMenuItem(new MenuItem(name, description, category,
                    BigDecimal.valueOf(price), label, status));
        }
    }

    private void seedTables() {
        table(101, 2, "Window", "AVAILABLE");
        table(102, 2, "Window", "AVAILABLE");
        table(103, 4, "Main Hall", "AVAILABLE");
        table(104, 4, "Main Hall", "AVAILABLE");
        table(105, 6, "Main Hall", "AVAILABLE");
        table(106, 4, "Courtyard", "AVAILABLE");
        table(107, 6, "Courtyard", "AVAILABLE");
        table(108, 2, "Terrace", "AVAILABLE");
        table(109, 8, "Private Dining", "AVAILABLE");
        table(110, 4, "Terrace", "MAINTENANCE");
    }

    private void table(int number, int seats, String section, String status) {
        if (tables.findByTableNumber(number).isEmpty()) {
            tableService.createDiningTable(new DiningTable(number, seats, section, status));
        }
    }

    private void seedGuestsAndBookings(LocalDate today) {
        Customer diya = guest("Diya Rao", "+91 90000 01001", "diya.rao", "Prefers a window seat.");
        Customer arjun = guest("Arjun Nair", "+91 90000 01002", "arjun.nair", "Usually visits with family.");
        Customer meera = guest("Meera Kulkarni", "+91 90000 01003", "meera.kulkarni", "Vegetarian.");
        Customer kabir = guest("Kabir Shah", "+91 90000 01004", "kabir.shah", "Prefers outdoor dining.");
        Customer sara = guest("Sara Joseph", "+91 90000 01005", "sara.joseph", "Mild spice level.");
        Customer nikhil = guest("Nikhil Das", "+91 90000 01006", "nikhil.das", "Prefers a quiet corner.");
        Customer zoya = guest("Zoya Khan", "+91 90000 01007", "zoya.khan", "Organises team lunches.");
        Customer vivaan = guest("Vivaan Roy", "+91 90000 01008", "vivaan.roy", "Likes the terrace.");
        guest("Ananya Iyer", "+91 90000 01009", "ananya.iyer", "Dairy-free options preferred.");
        guest("Rohan Menon", "+91 90000 01010", "rohan.menon", null);

        book("DEV-RSV-001", diya, 101, today.plusDays(1), "12:00", "13:30", 2, "CHECKED_IN",
                "Two glasses of lime soda on arrival.");
        book("DEV-RSV-002", arjun, 103, today.plusDays(1), "18:30", "20:00", 4, "CONFIRMED",
                "Please have a high chair ready.");
        book("DEV-RSV-003", meera, 103, today.plusDays(1), "20:00", "21:30", 3, "CONFIRMED",
                "Separate vegetarian menu, please.");
        book("DEV-RSV-004", kabir, 106, today.plusDays(2), "19:00", "20:30", 4, "CANCELLED",
                "Seat us near the fountain.");
        book("DEV-RSV-005", sara, 105, today.plusDays(2), "19:00", "21:00", 5, "CONFIRMED",
                "Bring the birthday cake after dinner.");
        book("DEV-RSV-006", nikhil, 102, today.plusDays(3), "13:00", "14:15", 2, "CONFIRMED",
                "Business lunch, one bill.");
        book("DEV-RSV-007", zoya, 109, today.plusDays(4), "12:30", "14:30", 8, "CONFIRMED",
                "Serve the starters family style.");
        book("DEV-RSV-008", vivaan, 108, today.plusDays(5), "19:30", "21:00", 2, "CONFIRMED",
                "Anniversary dinner, flowers if available.");
    }

    private Customer guest(String name, String phone, String alias, String notes) {
        String email = alias + "@guests.example.com";
        return customers.findFirstByEmailIgnoreCaseOrderByCustomerIdAsc(email)
                .orElseGet(() -> customerService.registerCustomer(new Customer(name, phone, email, notes)));
    }

    private void book(String code, Customer customer, int number, LocalDate date, String startTime, String endTime,
                      int guestCount, String status, String request) {
        // Codes stay fixed across days. Never reschedule a booking or undo a user's status change.
        if (reservations.existsByReservationCode(code)) {
            return;
        }
        LocalTime start = LocalTime.parse(startTime);
        LocalTime end = LocalTime.parse(endTime);
        var table = reservationService.getAvailableTables(date, start, end, guestCount).stream()
                .filter(candidate -> candidate.getTableNumber() == number)
                .findFirst();
        if (table.isEmpty()) {
            log.warn("Skipping {} because table {} is unavailable for this booking", code, number);
            return;
        }
        Reservation saved = reservationService.createReservation(
                new Reservation(code, customer, table.get(), date, start, end, guestCount, null, request));
        if ("CANCELLED".equals(status)) {
            reservationService.cancelReservation(saved.getReservationId());
        } else if ("CHECKED_IN".equals(status)) {
            reservationService.checkInCustomer(saved.getReservationId());
        }
    }
}
