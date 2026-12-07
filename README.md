# VeloFinance Android

A native Kotlin & Jetpack Compose Android application for **VeloFinance** featuring a coordinated **Dark & Light dual-theme design system**, **INR-only (₹)** financial operations with Indian number grouping (`en-IN`), full integration with the VeloFinance REST API, and hardware-backed **Fingerprint Login** via AndroidX `BiometricPrompt` and `AndroidKeyStore`.

## Key Features

- **Dual Dark & Light Themes**: Complete dark (deep midnight navy + graphite + emerald) and light (warm ivory + elevated white + forest emerald) semantic token systems with **System / Light / Dark** switching in Settings, immediate live updates without restarting, edge-to-edge system bar contrast adaptation, and local DataStore persistence.
- **INR-Only Finance System (`₹`)**: Indian Rupee (`INR`) is the sole currency across registration, profile updates, transaction entry, budgets, and analytics, formatted with `en-IN` grouping (e.g., `₹1,25,000.00`).
- **Landing & Auth**: Branded onboarding screen and combined Sign In / Create Account flow with inline rupee validation and real JWT authentication.
- **Dashboard**: Available balance (`initialBalance + totalIncome - totalExpenses`), Total Income & Total Expenses StatCards, Current-Month Budget progress bar, and recent transactions.
- **Transactions**: Debounced search, type filter (`All` / `Income` / `Expense`), category filter, sort options, pull-to-refresh, bottom-sheet Add/Edit modal with themed DatePicker, and confirmed deletion.
- **Analytics**: Interactive Income vs Expenses over time bar chart, Category-wise Expense Breakdown donut chart, and Monthly Budget vs Actual comparison.
- **Settings**: Appearance selector (`System` / `Light` / `Dark`), profile name & starting balance (`₹`), monthly spending limit (`₹`), **Fingerprint Login** toggle, and confirmed logout.

## Backend API Configuration

The app targets the VeloFinance REST endpoints:

- `POST /api/auth/register` (sends `currency: "INR"`)
- `POST /api/auth/login`
- `GET /api/auth/me`
- `PUT /api/auth/profile` (sends `currency: "INR"`)
- `GET /api/transactions` (`search`, `type`, `category`, `sort`)
- `POST /api/transactions`
- `PUT /api/transactions/:id`
- `DELETE /api/transactions/:id`
- `GET /api/budgets/current`
- `POST /api/budgets`

### Setting `VELOFINANCE_API_URL`

By default, `BuildConfig.API_BASE_URL` points to `http://10.0.2.2:5000/api/` (which reaches `localhost:5000` on your host machine from an Android emulator).

Set the `VELOFINANCE_API_URL` environment variable before building to target another host:

- **Android Emulator**: `http://10.0.2.2:5000/api/`
- **Physical Android Device (LAN)**: `http://<YOUR_COMPUTER_LAN_IP>:5000/api/` (ensure your backend enforces INR-only validation server-side)
- **Production Backend**: `https://your-velofinance-api.example.com/api/`

## Testing & Build Commands

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest --tests com.example.VeloFinanceDomainTest
```
