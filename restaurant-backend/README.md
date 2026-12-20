# Restaurant Table Reservation System API

Spring Boot 4.2.0 · Java 21 target · MySQL · [Postman collection](postman/Restaurant.postman_collection.json) · [Local environment](postman/Restaurant.local.postman_environment.json)

## Start the backend

Run the following commands from `restaurant-backend` in zsh or Bash with a JDK supporting Java 21 and MySQL running on port 3306. The local database `restaurant_db` must exist. The application defaults to Hibernate schema update. For an existing five-table schema, you can export `SPRING_JPA_HIBERNATE_DDL_AUTO=validate` to prevent schema updates.

```sh
printf 'MySQL user  '
read -r DB_USERNAME
printf 'MySQL password  '
read -rs DB_PASSWORD
printf '\n'
export DB_USERNAME DB_PASSWORD
```

The base URL is `http://localhost:8081`. The default `DB_URL` is `jdbc:mysql://localhost:3306/restaurant_db`. Set it in the same shell to select a dedicated test database. Keep credentials out of Postman, source files and Git.

Start the server with `./mvnw spring-boot:run`. For a clean build and test run, use `./mvnw clean test` and `./mvnw clean package` before starting the server. Most integration tests skip when the credential variables are missing.

## Load development sample data

With the existing five tables in MySQL `restaurant_db` and the credentials above, run this from `restaurant-backend` to seed and serve the API on port 8081.

```sh
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev -Dspring-boot.run.arguments=--app.seed.enabled=true
```

If the API is already running, use this command to seed once and exit without opening a second HTTP port.

```sh
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev -Dspring-boot.run.arguments="--app.seed.enabled=true --spring.main.web-application-type=none"
```

The `dev` profile validates the schema and defaults `app.seed.enabled` to `false`. The runner requires both `dev` and an explicit `true`. Either `demo` or `prod` disables it even when combined with `dev`. Check any `DB_URL` override before opting in.

On an empty schema the transaction adds 5 categories, 15 items priced in INR, 10 tables, 10 guests and 8 reservations. The dates are one to five days after insertion. On the second day, table 106 has a cancellation you can use to check availability. On the first day, table 103 has consecutive bookings from 18:30 to 21:30.

Restarts match category names, item names within a category, table numbers 101–110, guest addresses under `@guests.example.com` and codes `DEV-RSV-001` through `DEV-RSV-008`. Existing records keep their values, including booking dates and status. A new booking is skipped with a warning if the requested table is unavailable or too small. No cleanup or reset runs.

## Run the Postman tests

1. Import both JSON files linked above into Postman and select **Restaurant Table Reservation System API - Local**.
2. Use a test database. Set `reservationDate` to a future date in `YYYY-MM-DD` format and choose a short, unique alphanumeric `runTag` for cleanup. The default date is `2030-06-15`. The collection assumes table numbers 41 and 51 are free and ID 2147483647 is absent.
3. Run the collection once in order, or run an individual folder from request 01. Each folder creates its own prerequisites. The number in brackets is the expected HTTP status. Stop a manual run if a setup request fails.
4. Successful creates save IDs in the environment. `reservationId` identifies the original booking and `replacementId` identifies its replacement. Table numbers in the booking folders use a folder prefix followed by the generated customer ID. Use the returned `tableId` for references.
5. In **Reservation Workflow Tests**, follow steps 01–12 from guest creation through check-in. Inspect availability by looking for the saved table ID, since other tables may be free. Steps 13–20 check blocking after check-in, cancelled check-in, capacity, missing references and maintenance. **Error and Validation Tests** includes deliberately malformed JSON and an unsupported PATCH.

### Optional command-line verification

Use Node.js with npm in another terminal. Newman sends the requests. The separate verifier checks the actual responses, including statuses, returned data, availability, reservation state and error fields. Postman scripts only manage IDs.

```sh
reportDir=$(mktemp -d)
tag="run$(date +%s)"
echo "Test tag $tag"
npx --yes newman@6.2.3 run postman/Restaurant.postman_collection.json \
  -e postman/Restaurant.local.postman_environment.json --env-var "runTag=$tag" \
  --ignore-redirects -r json --reporter-json-export "$reportDir/run.json" &&
  node postman/verify-report.mjs "$reportDir/run.json"
```

For the workflow alone, add `--folder "Reservation Workflow Tests"` to Newman and append `"Reservation Workflow Tests"` to the verifier command. Keep the report private and outside Git because list responses can contain customer details.

### Cleanup

Reservation DELETE retains history. A successful full run leaves five reservations, three customers and three tables. The workflow alone leaves two reservations, one customer and one table. On the test database, use the exact tag from the run to review the retained IDs.

```sql
SET @tag = 'demo8';
SELECT r.reservation_id, r.reservation_code, r.status, c.customer_id, t.table_id
FROM reservations r
JOIN customers c ON c.customer_id = r.customer_id
JOIN dining_tables t ON t.table_id = r.table_id
WHERE c.notes = CONCAT('Postman ', @tag)
  AND t.section_name = CONCAT('Terrace ', @tag)
  AND r.reservation_code IN (CONCAT('PM-', @tag, '-', c.customer_id, '-A'),
                             CONCAT('PM-', @tag, '-', c.customer_id, '-B'));
```

Remove only the reviewed test IDs in a MySQL transaction, starting with reservations, then customers and dining tables. Keep foreign-key checks enabled. If a run stops early, check its successful create responses for other test IDs.

## All 28 endpoints

Use `Accept: application/json` and send JSON bodies with `Content-Type: application/json`. The first 25 routes follow this matrix. GET on a collection returns an array. POST and PUT return the saved object. DELETE returns an empty body.

| Resource | POST 201 · GET 200 | GET 200 · PUT 200 · DELETE 204 | ID field |
|---|---|---|---|
| Menu categories | `/api/menu-categories` | `/api/menu-categories/{id}` | `categoryId` |
| Menu items | `/api/menu-items` | `/api/menu-items/{id}` | `itemId` |
| Dining tables | `/api/dining-tables` | `/api/dining-tables/{id}` | `tableId` |
| Customers | `/api/customers` | `/api/customers/{id}` | `customerId` |
| Reservations | `/api/reservations` | `/api/reservations/{id}` | `reservationId` |

| Method | Reservation route | Success |
|---|---|---|
| GET | `/api/reservations/availability?reservationDate=2030-06-15&startTime=18:00&endTime=20:00&guestCount=2` | 200, eligible tables |
| POST | `/api/reservations/{id}/cancel` | 200, `CANCELLED` reservation |
| POST | `/api/reservations/{id}/check-in` | 200, `CHECKED_IN` reservation |

All four availability parameters are required. Both action POSTs take an empty body.

## Example bodies

Use the full required fields on POST and PUT. Omit the resource's own ID on create. On update, any supplied ID must match the positive URL ID. Replace the example relationship IDs with values returned by earlier creates.

**Menu category** · Names are unique ignoring case and surrounding spaces.

```json
{"categoryName":"Starters","description":"Small plates","active":true}
```

**Menu item** · Use a positive price with up to two decimal places. Dietary labels accept free text up to 50 characters. Availability is `AVAILABLE` or `UNAVAILABLE`.

```json
{"itemName":"Paneer tikka","category":{"categoryId":1},"price":185.50,"dietaryLabel":"Vegetarian","availabilityStatus":"AVAILABLE"}
```

**Dining table** · Use a unique table number, positive capacity and status `AVAILABLE` or `MAINTENANCE`.

```json
{"tableNumber":41,"seatingCapacity":4,"sectionName":"Courtyard","tableStatus":"AVAILABLE"}
```

**Customer** · Supply a name and phone with 7–15 digits. Email and notes are optional.

```json
{"customerName":"Isha Rao","phone":"+91 98765 43210","email":"isha.rao@example.org"}
```

**Reservation** · The server generates a code when omitted. Supplied nonblank codes must be unique.

```json
{
  "customer": {"customerId": 2},
  "diningTable": {"tableId": 3},
  "reservationDate": "2030-06-15",
  "startTime": "18:00",
  "endTime": "20:00",
  "guestCount": 2,
  "specialRequest": "Window seat if possible"
}
```

## Reservation rules

- The customer and table must exist. The table must be available, with enough seats for the positive guest count.
- Start time must precede end time on the same date. The server rejects past starts and compares times to the second.
- Confirmed and checked-in bookings block overlaps on the same table and date. A booking can begin when the previous one ends.
- Creation assigns `CONFIRMED`. PUT preserves the original code and status. Use the action routes to change status.
- Both DELETE and cancellation retain the reservation with status `CANCELLED` and release the slot. Cancelled reservations cannot be edited or checked in. Their customer and table remain protected from deletion.

## Errors

Expect 400 for validation or malformed JSON, 404 for missing records, 405 for unsupported methods, 409 for duplicates, blocked deletions or booking conflicts, and 500 for unexpected failures. Field errors appear under `validationErrors` when applicable.

```json
{
  "timestamp": "2026-12-19T12:05:19.835306Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Guest count exceeds table capacity",
  "path": "/api/reservations",
  "validationErrors": {"guestCount": "Guest count exceeds table capacity"}
}
```
