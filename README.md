# HappyShop

A JavaFX project developed in IntelliJ using Maven (JDK 25, JavaFX 25), designed for CI553 coursework.

## ➡️ Setup

After opening the project in IntelliJ:
- Go to the `systemSetup` package.
- Run `SetOrderFileSystem` and `SetDatabase` **once only** to set up initial files and database.


## 🚀 Running the System

- Run `Launcher` each time you want to start the system. The **Control Centre** window opens: click **Demo setup**
  to open one screen of each role, or open screens individually.
- Extra Notes:
  If the database throws exceptions following a **branch switch** or when running on a **new machine**,
  run `SetDatabase` again to recreate a clean database.


## ⚠️ JavaFX Warning:  
If IntelliJ shows a harmless JavaFX native‑access warning during development,
see the comment in Launcher.java for details.

## ✨ Improvements in this fork
- **Organised trolley** – `OrganizedTrolley` merges duplicate products (combining quantities) and keeps them sorted by product ID. Selected via the `createTrolley()` factory method overridden in `OrganizedCustomerModel`.
- **Stock shortage handling** – at checkout, products with insufficient stock are removed from the trolley and the customer is told in the `RemoveProductNotifier` window (closed on Cancel or a successful checkout).
- **Bug fix** – the trolley now stores copies of products, so adding the same search result twice no longer shares/double-counts one object.
- **Build fix** – removed a stray compile-scope `junit-jupiter-api 6.1.3` dependency that broke `mvn test`.
- **Control Centre (new home screen)** – instead of opening 9 overlapping windows at start-up, `Launcher` now opens one
  Control Centre window with a built-in "How to use" guide. Open any number of Customer / Picker / Order Dashboard /
  Warehouse screens from it, use **Demo setup** (one of each), **Arrange** (tile windows neatly), **Close all**, and
  **Shut down** (replaces the separate Emergency Exit window). Screens are numbered (`#1`, `#2`) and get live data as soon as they open.
- New unit tests: `OrganizedTrolleyTest`, `OrganizedCustomerModelTest`.

Command line (JDK 25): `mvn test` and `mvn javafx:run`.

## 📌 Summary
- JavaFX project
- Developed in IntelliJ with Maven
- Easy setup and run
