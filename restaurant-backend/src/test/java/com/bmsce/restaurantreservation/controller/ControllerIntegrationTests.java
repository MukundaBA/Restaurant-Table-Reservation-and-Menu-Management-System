package com.bmsce.restaurantreservation.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.repository.DiningTableRepository;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named = "DB_USERNAME", matches = ".+")
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".*")
class ControllerIntegrationTests {

    private static final String CATEGORIES = "/api/menu-categories";
    private static final String ITEMS = "/api/menu-items";
    private static final String TABLES = "/api/dining-tables";
    private static final String CUSTOMERS = "/api/customers";
    private static final String RESERVATIONS = "/api/reservations";
    private static final String AVAILABILITY = RESERVATIONS + "/availability";
    private static final String ANGULAR = "http://localhost:4200";

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private DiningTableRepository tables;

    private MockMvc mvc;
    private final LocalDate date = LocalDate.now().plusDays(2);

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void categoryCrud() throws Exception {
        int id = createCategory();
        read(CATEGORIES, "categoryId", id).andExpect(jsonPath("$.active").value(true));
        String name = "Updated " + UUID.randomUUID();
        update(CATEGORIES, id, """
                {"categoryId":%d,"categoryName":"%s","active":false}
                """.formatted(id, name))
                .andExpect(jsonPath("$.categoryName").value(name))
                .andExpect(jsonPath("$.active").value(false));
        deleteAndVerifyMissing(CATEGORIES, id);
    }

    @Test
    void itemCrudPreservesAndUpdatesTheCategoryReference() throws Exception {
        int category = createCategory();
        int id = create(ITEMS, "itemId", itemJson(category));
        read(ITEMS, "itemId", id)
                .andExpect(jsonPath("$.category.categoryId").value(category))
                .andExpect(jsonPath("$.category.categoryName").isNotEmpty())
                .andExpect(jsonPath("$.price").value(125.50));
        int other = createCategory();
        update(ITEMS, id, itemJson(other)).andExpect(jsonPath("$.category.categoryId").value(other));
        mvc.perform(get(ITEMS + "/{id}", id)).andExpect(jsonPath("$.category.categoryId").value(other));
        deleteAndVerifyMissing(ITEMS, id);
    }

    @Test
    void tableCrud() throws Exception {
        int number = nextTableNumber();
        int id = create(TABLES, "tableId", tableJson(number, 4, "AVAILABLE"));
        read(TABLES, "tableId", id).andExpect(jsonPath("$.tableNumber").value(number));
        update(TABLES, id, tableJson(number, 6, "AVAILABLE"))
                .andExpect(jsonPath("$.seatingCapacity").value(6));
        deleteAndVerifyMissing(TABLES, id);
    }

    @Test
    void customerCrud() throws Exception {
        int id = createCustomer();
        read(CUSTOMERS, "customerId", id).andExpect(jsonPath("$.customerName").value("Test guest"));
        update(CUSTOMERS, id, """
                {"customerName":"Updated guest","phone":"9876543210","notes":"Window seat"}
                """).andExpect(jsonPath("$.notes").value("Window seat"));
        deleteAndVerifyMissing(CUSTOMERS, id);
    }

    @Test
    void reservationCrudRetainsCancelledRecordOnDelete() throws Exception {
        int customer = createCustomer();
        int table = createTable(4, "AVAILABLE");
        int id = book(customer, table);
        read(RESERVATIONS, "reservationId", id)
                .andExpect(jsonPath("$.customer.customerId").value(customer))
                .andExpect(jsonPath("$.diningTable.tableId").value(table))
                .andExpect(jsonPath("$.reservationDate").value(date.toString()))
                .andExpect(jsonPath("$.reservationCode").isNotEmpty())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        update(RESERVATIONS, id, bookingJson(customer, table, 4))
                .andExpect(jsonPath("$.guestCount").value(4))
                .andExpect(jsonPath("$.reservationId").value(id));
        mvc.perform(delete(RESERVATIONS + "/{id}", id))
                .andExpect(status().isNoContent()).andExpect(content().string(""));
        reload();
        mvc.perform(get(RESERVATIONS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        available(date, "18:00", "20:00", 4).andExpect(jsonPath("$[*].tableId", hasItem(table)));
    }

    @Test
    void availabilityFiltersByCapacityStatusDateAndOverlap() throws Exception {
        int booked = createTable(4, "AVAILABLE");
        int free = createTable(4, "AVAILABLE");
        int small = createTable(2, "AVAILABLE");
        int inactive = createTable(6, "MAINTENANCE");
        book(createCustomer(), booked);

        available(date, "19:00", "21:00", 4)
                .andExpect(jsonPath("$[*].tableId", hasItem(free)))
                .andExpect(jsonPath("$[*].tableId", not(hasItem(small))))
                .andExpect(jsonPath("$[*].tableId", not(hasItem(inactive))))
                .andExpect(jsonPath("$[*].tableId", not(hasItem(booked))));
        available(date, "17:00", "18:00", 4).andExpect(jsonPath("$[*].tableId", hasItem(booked)));
        available(date, "20:00:00", "21:00:00", 4).andExpect(jsonPath("$[*].tableId", hasItem(booked)));
        available(date.plusDays(1), "18:00", "20:00", 4).andExpect(jsonPath("$[*].tableId", hasItem(booked)));
    }

    @Test
    void cancellingReleasesTableAndPreventsCheckIn() throws Exception {
        int customer = createCustomer();
        int table = createTable(4, "AVAILABLE");
        int id = book(customer, table);
        available(date, "18:00", "20:00", 2).andExpect(jsonPath("$[*].tableId", not(hasItem(table))));
        mvc.perform(post(RESERVATIONS + "/{id}/cancel", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.reservationId").value(id))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        reload();
        available(date, "18:00", "20:00", 2).andExpect(jsonPath("$[*].tableId", hasItem(table)));
        book(customer, table);
        mvc.perform(post(RESERVATIONS + "/{id}/check-in", id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("cancelled")));
    }

    @Test
    void checkedInReservationBlocksOverlappingBookings() throws Exception {
        int customer = createCustomer();
        int table = createTable(4, "AVAILABLE");
        int id = book(customer, table);
        mvc.perform(post(RESERVATIONS + "/{id}/check-in", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_IN"));
        reload();
        available(date, "19:00", "20:00", 2).andExpect(jsonPath("$[*].tableId", not(hasItem(table))));
        mvc.perform(post(RESERVATIONS).contentType(APPLICATION_JSON).content(bookingJson(customer, table, 2)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("overlapping")));
    }

    @Test
    void rejectsPartialOverlapWithConfirmedReservation() throws Exception {
        int table = createTable(4, "AVAILABLE");
        book(createCustomer(), table);
        String request = """
                {"customer":{"customerId":%d},"diningTable":{"tableId":%d},"reservationDate":"%s",
                 "startTime":"19:30","endTime":"21:00","guestCount":2}
                """.formatted(createCustomer(), table, date);
        mvc.perform(post(RESERVATIONS).contentType(APPLICATION_JSON).content(request))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("overlapping")));
    }

    @Test
    void returnsNotFoundForUnknownReservationAndBadRequestForMalformedId() throws Exception {
        for (String id : new String[]{"abc", "-1", "0"}) {
            String path = RESERVATIONS + "/" + id;
            expectError(mvc.perform(get(path)), HttpStatus.BAD_REQUEST, path)
                    .andExpect(jsonPath("$.validationErrors.id").isNotEmpty());
        }
        String missing = RESERVATIONS + "/" + Integer.MAX_VALUE;
        expectError(mvc.perform(get(missing)), HttpStatus.NOT_FOUND, missing)
                .andExpect(jsonPath("$.message", containsString("Reservation not found")));
    }

    @Test
    void rejectsBookingAboveCapacity() throws Exception {
        String request = bookingJson(createCustomer(), createTable(2, "AVAILABLE"), 3);
        invalidPost(RESERVATIONS, request, "guestCount").andExpect(jsonPath("$.message", containsString("capacity")));
    }

    @Test
    void rejectsBookingIneligibleTable() throws Exception {
        String request = bookingJson(createCustomer(), createTable(4, "MAINTENANCE"), 2);
        mvc.perform(post(RESERVATIONS).contentType(APPLICATION_JSON).content(request))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("unavailable")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Customer", "Dining table"})
    void rejectsMissingReservationReference(String missing) throws Exception {
        int customer = missing.equals("Customer") ? -1 : createCustomer();
        int table = missing.equals("Dining table") ? -1 : createTable(4, "AVAILABLE");
        mvc.perform(post(RESERVATIONS).contentType(APPLICATION_JSON).content(bookingJson(customer, table, 2)))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.message", containsString(missing)));
    }

    @ParameterizedTest
    @CsvSource({"18:00,18:00,2,endTime", "20:00,18:00,2,endTime", "18:00,19:00,0,guestCount",
            "invalid,19:00,2,startTime", "18:00,19:00,-1,guestCount", "18:00,19:00,abc,guestCount"})
    void rejectsInvalidAvailabilityParameters(String start, String end, String guests, String field) throws Exception {
        ResultActions response = mvc.perform(get(AVAILABILITY).param("reservationDate", date.toString())
                .param("startTime", start).param("endTime", end).param("guestCount", guests));
        expectError(response, HttpStatus.BAD_REQUEST, AVAILABILITY)
                .andExpect(jsonPath("$.validationErrors." + field).isNotEmpty());
    }

    @Test
    void rejectsMissingAvailabilityParametersAndMalformedJson() throws Exception {
        expectError(mvc.perform(get(AVAILABILITY)), HttpStatus.BAD_REQUEST, AVAILABILITY)
                .andExpect(jsonPath("$.validationErrors.reservationDate").isNotEmpty());
        invalidPost(CUSTOMERS, "{").andExpect(jsonPath("$.message", containsString("JSON")));
        invalidPost(RESERVATIONS, """
                {"reservationDate":"private-invalid-value"}
                """).andExpect(content().string(not(containsString("private-invalid-value"))));
    }

    @Test
    void reportsAllMissingFieldsForEachResource() throws Exception {
        invalidPost(CATEGORIES, "{}", "categoryName", "active");
        invalidPost(ITEMS, "{}", "itemName", "price", "availabilityStatus", "category");
        invalidPost(TABLES, "{}", "tableNumber", "seatingCapacity", "sectionName", "tableStatus");
        invalidPost(CUSTOMERS, "{}", "customerName", "phone");
        invalidPost(RESERVATIONS, "{}", "customer", "diningTable", "reservationDate", "startTime", "endTime",
                "guestCount");
    }

    @Test
    void rejectsBlankAndOversizedFieldsOnCreateAndUpdate() throws Exception {
        String longText = "x".repeat(501);
        invalidPost(CATEGORIES, """
                {"categoryName":"   ","active":true,"description":"%s"}
                """.formatted(longText), "categoryName", "description");
        invalidPost(ITEMS, """
                {"itemName":"%s","price":10,"availabilityStatus":"AVAILABLE","category":{"categoryId":1},
                 "description":"%s","dietaryLabel":"%s"}
                """.formatted("x".repeat(151), longText, "x".repeat(51)), "itemName", "description", "dietaryLabel");
        invalidPost(TABLES, """
                {"tableNumber":1,"seatingCapacity":4,"sectionName":" ","tableStatus":"AVAILABLE"}
                """, "sectionName");
        invalidPost(CUSTOMERS, """
                {"customerName":" ","phone":"9876543210","notes":"%s"}
                """.formatted(longText), "customerName", "notes");
        String path = CATEGORIES + "/" + createCategory();
        expectError(mvc.perform(put(path).contentType(APPLICATION_JSON).content("""
                {"categoryName":"%s","active":true}
                """.formatted("x".repeat(101)))), HttpStatus.BAD_REQUEST, path)
                .andExpect(jsonPath("$.validationErrors.categoryName").isNotEmpty());
    }

    @Test
    void reportsInvalidContactDetailsAndAllowsFormattedPhoneNumbers() throws Exception {
        invalidPost(CUSTOMERS, """
                {"customerName":"Test","phone":"123-abc","email":"bad-address"}
                """, "email", "phone");
        invalidPost(CUSTOMERS, """
                {"customerName":"Test","phone":"9876543210","email":"guest@localhost"}
                """, "email");
        create(CUSTOMERS, "customerId", """
                {"customerName":"Test","phone":"+91 98765-43210","email":"guest@example.org"}
                """);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositivePriceCapacityAndGuestCount(int value) throws Exception {
        invalidPost(ITEMS, JsonPath.parse(itemJson(1)).set("$.price", value).jsonString(), "price");
        invalidPost(TABLES, tableJson(nextTableNumber(), value, "AVAILABLE"), "seatingCapacity");
        invalidPost(RESERVATIONS, bookingJson(1, 1, value), "guestCount");
    }

    @Test
    void validatesPricePrecisionAndCategoryReference() throws Exception {
        invalidPost(ITEMS, JsonPath.parse(itemJson(1)).set("$.price", 0.001).jsonString(), "price");
        invalidPost(ITEMS, JsonPath.parse(itemJson(1)).set("$.price", 100000000).jsonString(), "price");
        String noId = JsonPath.parse(itemJson(1)).delete("$.category.categoryId").jsonString();
        invalidPost(ITEMS, noId, "category.categoryId");
        expectError(postJson(ITEMS, itemJson(Integer.MAX_VALUE)), HttpStatus.NOT_FOUND, ITEMS)
                .andExpect(jsonPath("$.message", containsString("Category not found")));
    }

    @Test
    void acceptsFreeFormDietaryLabelsAndRejectsUnsupportedStatuses() throws Exception {
        String item = """
                {"itemName":"Soup","price":45.00,"category":{"categoryId":%d},
                 "availabilityStatus":"UNAVAILABLE","dietaryLabel":"Vegan, nut-free"}
                """.formatted(createCategory());
        postJson(ITEMS, item).andExpect(status().isCreated())
                .andExpect(jsonPath("$.dietaryLabel").value("Vegan, nut-free"))
                .andExpect(jsonPath("$.availabilityStatus").value("UNAVAILABLE"));
        String invalidItem = JsonPath.parse(item).set("$.availabilityStatus", "MAINTENANCE").jsonString();
        invalidPost(ITEMS, invalidItem, "availabilityStatus");
        invalidPost(TABLES, tableJson(nextTableNumber(), 4, "UNAVAILABLE"), "tableStatus");
        String invalidBooking = JsonPath.parse(bookingJson(1, 1, 2)).put("$", "status", "WAITING").jsonString();
        invalidPost(RESERVATIONS, invalidBooking, "status");
    }

    @Test
    void rejectsReferencesWithoutIds() throws Exception {
        String json = bookingJson(createCustomer(), 1, 2);
        for (String field : new String[]{"customer.customerId", "diningTable.tableId"}) {
            invalidPost(RESERVATIONS, JsonPath.parse(json).delete("$." + field).jsonString(), field);
        }
    }

    @Test
    void rejectsPastAndOutOfOrderReservations() throws Exception {
        String json = bookingJson(createCustomer(), createTable(4, "AVAILABLE"), 2);
        String yesterday = LocalDate.now().minusDays(1).toString();
        String past = JsonPath.parse(json).set("$.reservationDate", yesterday).jsonString();
        invalidPost(RESERVATIONS, past, "reservationDate");
        invalidPost(RESERVATIONS, JsonPath.parse(json).set("$.endTime", "18:00").jsonString(), "endTime");
        invalidPost(RESERVATIONS, JsonPath.parse(json).set("$.endTime", "17:00").jsonString(), "endTime");
    }

    @Test
    void acceptsConsecutiveReservationsForTheSameTable() throws Exception {
        int table = createTable(4, "AVAILABLE");
        book(createCustomer(), table);
        String next = JsonPath.parse(bookingJson(createCustomer(), table, 2))
                .set("$.startTime", "20:00").set("$.endTime", "21:00").jsonString();
        create(RESERVATIONS, "reservationId", next);
        available(date, "20:00", "21:00", 2).andExpect(jsonPath("$[*].tableId", not(hasItem(table))));
    }

    @Test
    void returnsConflictForDuplicateTableNumber() throws Exception {
        String json = tableJson(nextTableNumber(), 4, "AVAILABLE");
        create(TABLES, "tableId", json);
        expectError(postJson(TABLES, json), HttpStatus.CONFLICT, TABLES)
                .andExpect(jsonPath("$.message", containsString("Table number already exists")));
    }

    @Test
    void returnsConflictForDuplicateReservationCodeOnDifferentTables() throws Exception {
        int guest = createCustomer();
        String code = UUID.randomUUID().toString();
        var booking = JsonPath.parse(bookingJson(guest, createTable(4, "AVAILABLE"), 2))
                .put("$", "reservationCode", code);
        create(RESERVATIONS, "reservationId", booking.jsonString());
        String second = booking.set("$.diningTable.tableId", createTable(4, "AVAILABLE")).jsonString();
        expectError(postJson(RESERVATIONS, second), HttpStatus.CONFLICT, RESERVATIONS)
                .andExpect(jsonPath("$.message", containsString("Reservation code already exists")));
    }

    @ParameterizedTest
    @ValueSource(strings = {CUSTOMERS, TABLES})
    void protectsResourcesReferencedByReservations(String resource) throws Exception {
        int guest = createCustomer();
        int table = createTable(4, "AVAILABLE");
        book(guest, table);
        String path = resource + "/" + (resource.equals(CUSTOMERS) ? guest : table);
        expectError(mvc.perform(delete(path)), HttpStatus.CONFLICT, path)
                .andExpect(jsonPath("$.message", containsString("referenced by reservations")));
    }

    @Test
    void unsupportedMethodIncludesAllowedMethods() throws Exception {
        expectError(mvc.perform(patch(CUSTOMERS)), HttpStatus.METHOD_NOT_ALLOWED, CUSTOMERS)
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("GET")));
    }

    @Test
    void rejectsMismatchedRequestIdAndDeletionOfReferencedCategory() throws Exception {
        int category = createCategory();
        create(ITEMS, "itemId", itemJson(category));
        mvc.perform(put(CATEGORIES + "/{id}", category).contentType(APPLICATION_JSON)
                        .content("""
                                {"categoryId":-1,"categoryName":"Changed","active":true}
                                """))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("ID")));
        mvc.perform(delete(CATEGORIES + "/{id}", category)).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings = {CATEGORIES, ITEMS, TABLES, CUSTOMERS, RESERVATIONS})
    void allowsAngularRequestsAndPreflightOnlyFromConfiguredOrigin(String resource) throws Exception {
        mvc.perform(get(resource).header(HttpHeaders.ORIGIN, ANGULAR))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ANGULAR));
        mvc.perform(post(resource).header(HttpHeaders.ORIGIN, ANGULAR).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ANGULAR));
        mvc.perform(options(resource).header(HttpHeaders.ORIGIN, ANGULAR)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ANGULAR))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString("POST")));
        mvc.perform(options(resource).header(HttpHeaders.ORIGIN, "http://localhost:4201")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    private ResultActions expectError(ResultActions response, HttpStatus expected, String path) throws Exception {
        return response.andExpect(status().is(expected.value()))
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(expected.value()))
                .andExpect(jsonPath("$.error").value(expected.getReasonPhrase()))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value(path))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist());
    }

    private ResultActions postJson(String resource, String json) throws Exception {
        return mvc.perform(post(resource).contentType(APPLICATION_JSON).content(json));
    }

    private ResultActions invalidPost(String resource, String json, String... fields) throws Exception {
        ResultActions response = expectError(postJson(resource, json), HttpStatus.BAD_REQUEST, resource);
        for (String field : fields) {
            response.andExpect(jsonPath("$.validationErrors['" + field + "']").isNotEmpty());
        }
        return response;
    }

    private int create(String resource, String idField, String json) throws Exception {
        String body = postJson(resource, json)
                .andExpect(status().isCreated()).andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$." + idField).isNumber())
                .andReturn().getResponse().getContentAsString();
        reload();
        return JsonPath.read(body, "$." + idField);
    }

    private ResultActions read(String resource, String idField, int id) throws Exception {
        mvc.perform(get(resource)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*]." + idField, hasItem(id)));
        return mvc.perform(get(resource + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$." + idField).value(id));
    }

    private ResultActions update(String resource, int id, String json) throws Exception {
        ResultActions response = mvc.perform(put(resource + "/{id}", id).contentType(APPLICATION_JSON).content(json))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON));
        reload();
        return response;
    }

    private void deleteAndVerifyMissing(String resource, int id) throws Exception {
        mvc.perform(delete(resource + "/{id}", id)).andExpect(status().isNoContent()).andExpect(content().string(""));
        reload();
        mvc.perform(get(resource + "/{id}", id)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    private void reload() {
        entityManager.flush();
        entityManager.clear();
    }

    private int createCategory() throws Exception {
        return create(CATEGORIES, "categoryId", """
                {"categoryName":"Test %s","active":true}
                """.formatted(UUID.randomUUID()));
    }

    private String itemJson(int category) {
        return """
                {"itemName":"Soup","price":125.50,"availabilityStatus":"AVAILABLE","category":{"categoryId":%d}}
                """.formatted(category);
    }

    private int nextTableNumber() {
        return tables.findAll().stream().mapToInt(DiningTable::getTableNumber).max().orElse(0) + 1;
    }

    private String tableJson(int number, int capacity, String tableStatus) {
        return """
                {"tableNumber":%d,"seatingCapacity":%d,"sectionName":"Patio","tableStatus":"%s"}
                """.formatted(number, capacity, tableStatus);
    }

    private int createTable(int capacity, String tableStatus) throws Exception {
        return create(TABLES, "tableId", tableJson(nextTableNumber(), capacity, tableStatus));
    }

    private int createCustomer() throws Exception {
        return create(CUSTOMERS, "customerId", """
                {"customerName":"Test guest","phone":"9876543210"}
                """);
    }

    private String bookingJson(int customer, int table, int guests) {
        return """
                {"customer":{"customerId":%d},"diningTable":{"tableId":%d},"reservationDate":"%s",
                 "startTime":"18:00","endTime":"20:00","guestCount":%d}
                """.formatted(customer, table, date, guests);
    }

    private int book(int customer, int table) throws Exception {
        return create(RESERVATIONS, "reservationId", bookingJson(customer, table, 2));
    }

    private ResultActions available(LocalDate day, String start, String end, int guests) throws Exception {
        return mvc.perform(get(AVAILABILITY).param("reservationDate", day.toString())
                        .param("startTime", start).param("endTime", end).param("guestCount", String.valueOf(guests)))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
    }
}
