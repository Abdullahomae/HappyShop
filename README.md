# HappyShop

A JavaFX project developed in IntelliJ using Maven (JDK 25, JavaFX 25), designed for CI553 coursework.

## ➡️ Setup

After opening the project in IntelliJ:
- Go to the `systemSetup` package.
- Run `SetOrderFileSystem` and `SetDatabase` **once only** to set up initial files and database.
- Optional: run `SetSampleData` (after `SetDatabase`) to load demo data: realistic stock levels (some low / out of
  stock) and 15 sample orders from the last week (6 collected, 3 being picked, 6 waiting).
  The project already ships with this sample data loaded.


## 🚀 Running the System

- Run `Launcher` each time you want to start the system. Use the sidebar to switch between screens.
- Extra Notes:
  If the database throws exceptions following a **branch switch** or when running on a **new machine**,
  run `SetDatabase` again to recreate a clean database.


## 💻 Running on another computer (without IntelliJ)
1. Install **JDK 25** (e.g. Eclipse Temurin 25) and set `JAVA_HOME` to it.
2. Unzip the project, then double-click **`run.bat`** (or run `mvnw.cmd javafx:run`).
   The first run needs internet: the Maven wrapper downloads Maven and the libraries automatically.
3. If the database throws exceptions, run `SetDatabase` once (in IntelliJ: `systemSetup` package) to reset it.

Tests: `mvnw.cmd test`

## ⚠️ JavaFX Warning:  
If IntelliJ shows a harmless JavaFX native‑access warning during development,
see the comment in Launcher.java for details.

## ✨ Improvements in this fork
- **Organised trolley** – `OrganizedTrolley` merges duplicate products (combining quantities) and keeps them sorted by product ID. Selected via the `createTrolley()` factory method overridden in `OrganizedCustomerModel`.
- **Stock shortage handling** – at checkout, products with insufficient stock are removed from the trolley and the customer is told in the `RemoveProductNotifier` window (closed on Cancel or a successful checkout).
- **Bug fix** – the trolley now stores copies of products, so adding the same search result twice no longer shares/double-counts one object.
- **Build fix** – removed a stray compile-scope `junit-jupiter-api 6.1.3` dependency that broke `mvn test`.
- **Single main window** – instead of opening 9 overlapping windows at start-up, `Launcher` opens one window with a
  navigation sidebar (Home, Customer, Order Dashboard, Order Picker, Products, Warehouse, Reports, Shut down). The Home page explains each
  screen and how an order flows through the system. All screens share the same live data.
- **Consistent, cleaner look** – all screens use one stylesheet (`src/main/resources/happyshop.css`): card layout,
  aligned forms, monospace receipts/order lists. Dialogs (stock removal, warehouse history/errors) open on top of the
  main window. Each client can still be run on its own via `CustomerClient`, `PickerClient`, etc.
- **Keyword search (Customer)** – type part of a product name (e.g. "radio") to list matching in-stock products and
  pick one. Pressing Enter in the search fields also searches.
- **Quantity & trolley editing (Customer)** – choose how many to add (checked against stock), see the trolley total,
  and remove a selected item with **Remove Selected**.
- **Order details (Order Dashboard)** – click an order to see its items, total and the time of each status change;
  the details update live as the order moves Ordered → Progressing → Collected.
- **Customer names & "Your orders"** – the Customer page starts with a **Your name** box (required to check out).
  The name is saved in the order file and shown on the receipt, next to each order on the Order Dashboard, and in
  the Reports **Customers** table (orders placed and total spent). Under the trolley, **Your orders** lists every
  order placed under that name with its number, items, total, date and live status (Ordered / Progressing /
  Collected); click an order to see its full details. "Not you?" clears the name for the next customer.
- **Reports page (staff)** – orders by status, total revenue, items sold, number of customers, a customers table,
  best sellers, and low-stock alerts with an adjustable stock level.
- **Products page (staff)** – every product in one table (picture, ID, description, price, stock, status), with a
  filter box. Select a product to edit its description, price, picture and the number in stock (typed as the real
  amount), or delete it; **+ Add product** adds a new one. All input is validated.
- **Sample data** – `SetSampleData` loads 15 realistic orders from 9 named customers and stock levels so every screen has data to show.
- **Fix: resuming an order after a restart** – an order that was being picked when the system closed can now be
  picked again (previously the picker got an empty screen).
- Tests now write their orders to `target/test-orders`, so running the tests no longer adds orders to the shop data.
- Unit tests: `OrganizedTrolleyTest`, `OrganizedCustomerModelTest`, `CustomerFeaturesTest`, `SalesReportTest`, `ReportsModelTest`, `OrderHubResumeTest`,
  `OrderHubCustomerTest`, `ProductsModelTest` (42 tests in total).

Command line (JDK 25): `mvn test` and `mvn javafx:run`.

## 📌 Summary
- JavaFX project
- Developed in IntelliJ with Maven
- Easy setup and run
