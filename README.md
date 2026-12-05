# NH Shop Bill Manager

A complete, 100% offline Android billing, inventory, customer ledger, payment tracking, and sales reporting application built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Room Database (SQLite)**.

## Key Features

- **100% Offline**: No internet permission, no Firebase, no cloud APIs, no forced login. All business data stays on the device.
- **Business Dashboard**: Real-time Room-backed Today's Sales, Monthly Sales, Total Paid, Total Due, Estimated Profit, 7-day sales chart, low stock alerts, recent invoices, and recent customers.
- **Billing Engine**: Precise `BigDecimal` monetary calculations, draft/finalized/cancelled invoice lifecycle, automatic unique invoice numbers, item & overall discounts, optional GST/tax, and atomic stock deduction/restoration via Room transactions.
- **PDF Generation & Printing**: Native Android `PdfDocument` generator supporting **A4**, **58mm**, and **80mm** receipt layouts with in-app preview, SAF PDF export, sharing, and `PrintManager` printing.
- **Customer & Product Management**: Full CRUD, duplicate mobile protection, customer purchase & due ledger, category management, low stock warnings, and stock movement audit logs.
- **Payment Management**: Cash, UPI, Bank Transfer, and Other methods; partial/full/pending tracking; independent payment transaction records.
- **Sales Reports**: Daily, Weekly, Monthly, Yearly, and Custom Date Range reports with PDF export.
- **Offline Backup & Restore**: Full JSON database export/import via Android Storage Access Framework with validation and confirmation.

## Tech Stack

- **Compile / Target SDK**: 35 | **Min SDK**: 26
- **JDK**: 17 | **Gradle**: 8.7 | **AGP**: 8.5.2 | **Kotlin**: 2.0.21
- **UI**: Jetpack Compose + Material 3 (Light & Dark themes)
- **Database**: Room 2.6.1 (KSP)
