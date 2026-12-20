# DineFlow Restaurant Manager

A college project for restaurant reservations, table availability, customers, and menu management.

## Screenshots

### Overview dashboard

<p align="center">
  <img src="docs/screenshots/overview.png" width="100%" alt="DineFlow overview dashboard" />
</p>

### Menu items

<p align="center">
  <img src="docs/screenshots/menu-items.png" width="100%" alt="DineFlow menu items page" />
</p>

## Run locally

### Requirements

- Java 21 or later.
- Node.js 24.15 or later, npm, and MySQL.
- A configured `restaurant_db` database with the project schema. The schema dump is in [database/restaurant_db.sql](database/restaurant_db.sql); importing it drops and recreates the tables, so use a fresh database or back up existing data first.

### Start the backend

From the repository root, start the backend without sample data in PowerShell:

```powershell
Set-Location .\restaurant-backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

The backend runs at `http://localhost:8081`. The development profile expects the database schema to be set up.

#### To also load the development sample data, use this command instead:

```powershell
Set-Location .\restaurant-backend
.\mvnw.cmd spring-boot:run `
  "-Dspring-boot.run.profiles=dev" `
  "-Dspring-boot.run.arguments=--app.seed.enabled=true"
```

On macOS or Linux, run the equivalent from the repository root:

```sh
cd restaurant-backend
./mvnw spring-boot:run \
  -Dspring-boot.run.profiles=dev \
  -Dspring-boot.run.arguments=--app.seed.enabled=true
```

### Start the frontend

In a second PowerShell terminal, run:

```powershell
Set-Location .\restaurant-frontend
npm ci
npm start
```

Open `http://localhost:4200` in your browser. Keep both terminals running.

## Features

- Dashboard with reservation and restaurant activity.
- Create and manage reservations, check table availability, and check guests in.
- Manage dining tables, customers, menu categories, and menu items.
- Search and filter the menu with photos of selected dishes.

## Reservation management

| Action | API endpoint |
| --- | --- |
| List and view reservations | `GET /api/reservations`, `GET /api/reservations/{id}` |
| Create and update reservations | `POST /api/reservations`, `PUT /api/reservations/{id}` |
| Find available tables | `GET /api/reservations/availability` |
| Cancel a reservation | `POST /api/reservations/{id}/cancel` |
| Check in a guest | `POST /api/reservations/{id}/check-in` |

The backend validates table capacity, booking conflicts, and reservation times.

## API tests

Import the [Postman collection](restaurant-backend/postman/Restaurant.postman_collection.json) and [local environment](restaurant-backend/postman/Restaurant.local.postman_environment.json). Use a test database because the requests create and modify data.

## Photo attribution

Menu photos: [Paneer tikka](https://commons.wikimedia.org/wiki/File:Paneer_Tikka_Shashlik_PK012.jpg) by PallaviKhale ([CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)); [dum biryani](https://commons.wikimedia.org/wiki/File:Dum_Biryani_Plate.jpg) by Umesh Tongbra ([CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/)); [fish curry](https://commons.wikimedia.org/wiki/File:Meen_curry_2.JPG) by Kalakki ([CC BY-SA 2.5](https://creativecommons.org/licenses/by-sa/2.5/)); [gulab jamun](https://commons.wikimedia.org/wiki/File:Two_Gulab_Jamun_in_a_plate_01.jpg) by Suyash.dwivedi ([CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)); [chicken ghee roast](https://commons.wikimedia.org/wiki/File:Chicken_ghee_roast.jpg) by Hasna e ([CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)); [crispy okra](https://commons.wikimedia.org/wiki/File:Bhindi_fry.jpg) by Joli Rumi ([CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)); [dal makhani](https://commons.wikimedia.org/wiki/File:Dal_Makhani.jpg) by Charles Haynes ([CC BY-SA 2.0](https://creativecommons.org/licenses/by-sa/2.0/)); [naan](https://commons.wikimedia.org/wiki/File:Naan.jpg) by Meha27Shikhi ([CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)); [mango lassi](https://commons.wikimedia.org/wiki/File:Mango_Lassi.jpg) by Ayshamarjana ([CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)).
