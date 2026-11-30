# FinanceTracker

A cross-platform Java desktop personal finance and budgeting application built with **Swing**, **FlatLaf**, **JFreeChart**, and **SQLite**.

FinanceTracker helps you track income, expenses, and debt in GBP (`£`) with exact penny-level accuracy, interactive charts, and UK progressive tax/National Insurance estimates — all stored locally on your machine.

---

## Features

- **Role-Aware Budgeting (`Employed` & `Student`)**
  - **Employed**: Automatically calculates UK progressive Income Tax (including the £100k–£125,140 personal allowance taper) and National Insurance contributions to estimate take-home pay for any time period.
  - **Student**: Tracks student loan payments and spending without tax/NI deductions.
- **Interactive Budget Dashboard**
  - Color-coded JFreeChart pie chart showing available funds, income sources, categorized expenses, and overspend warnings.
  - Financial Summary sidebar displaying Salary/Tax/NI (or Loan Amount), Other Income, Total Spent, Available Funds, and Remaining Debt.
  - Filterable across **Day**, **Month**, **Year**, and **All time**.
- **Transaction Management & Debt Paydown**
  - Log expenses and income across categories (`Entertainment`, `Rent`, `Food`, `Transport`, `Shopping`, `Student Loan Payment`, `Debt Payment`, and `Other`) using a calendar date picker.
  - **Debt Payment** (available when you have remaining debt) records the expense and automatically reduces your stored debt balance.
- **Paginated Transaction History**
  - Browse all transactions newest-first in a color-coded table (10 per page) with **Previous** / **Next** navigation.
  - Delete individual transactions with confirmation — deleting a `Debt Payment` automatically restores that amount to your remaining debt.
- **Spending Analytics**
  - Key metric cards (*Total Spent*, *Average Expense*, *Top Category*) filterable by **Month**, **Year**, or **All time**.
  - Three interactive charts:
    1. **Spending Over Time** (daily or monthly trend line chart)
    2. **Spending by Category** (sorted bar chart)
    3. **Income vs. Expenses** (monthly grouped bar chart)
- **Light & Dark Mode**
  - Detects your operating system's Light/Dark theme automatically on launch.
  - Switch themes anytime from any screen with a smooth animated transition.
- **Exact Money Handling & Local Storage**
  - All monetary math uses `BigDecimal` (rounded `HALF_UP` to 2 decimal places) and is persisted as exact `INTEGER` pence in SQLite.
  - Database and rolling log files are stored in your user data directory so the app works regardless of where it is launched from.

---

## Download & Run

### Windows (No Java Required)
1. Download `FinanceTracker-1.0.1-Windows.zip` from the [GitHub Releases](../../releases) page.
2. Extract the entire ZIP archive (keep `FinanceTracker.exe` alongside its `app/` and `runtime/` folders).
3. Double-click **`FinanceTracker.exe`**.

### macOS & Linux (or Windows with Java 17+)
1. Download `FinanceTracker.jar` from the [GitHub Releases](../../releases) page.
2. Run it with Java 17 or newer:
   ```bash
   java -jar FinanceTracker.jar
   ```

---

## How to Use

1. **First-Time Setup (Create Profile)**
   - On first launch, enter your name and choose your status (**Employed** or **Student**).
   - **Employed**: Enter your annual salary and any current debt.
   - **Student**: Enter your initial student finance payment (recorded automatically as income).
   - Click **Continue** to open your dashboard.

2. **Budget Dashboard**
   - Use the **Show** dropdown in the top-right to switch between **Day**, **Month**, **Year**, and **All time**.
   - Review your spending breakdown in the pie chart on the left and your **Financial Summary** on the right.
   - Click **Dark Mode / Light Mode** in the top-right to toggle the theme at any time.

3. **Adding a Transaction**
   - Click **Add Transaction** at the bottom of the dashboard.
   - Enter the amount, select a category, add a description, and pick a date using the calendar popup.
   - Selecting **Other** lets you choose whether the entry is an **Expense** or **Income**.
   - Selecting **Debt Payment** (shown only when your remaining debt is greater than `£0.00`) subtracts the payment from your stored debt.

4. **Viewing & Deleting History**
   - Click **History** in the Financial Summary sidebar.
   - Use **Previous** and **Next** to page through transactions when you have more than 10 entries.
   - Select any row and click **Delete Selected** to permanently remove it (with a confirmation prompt).

5. **Viewing Spending Analytics**
   - Click **Analytics** in the Financial Summary sidebar.
   - Switch between **Spending Over Time**, **Spending by Category**, and **Income vs. Expenses** tabs, and change the **Period** dropdown (`Month`, `Year`, `All time`).

6. **Editing Your Profile**
   - Click **Edit Profile** at the bottom of the dashboard to update your name, role, debt, or salary, or optionally clear all transaction history.
   - Switching between **Employed** and **Student** will prompt to clear existing transaction history so calculations stay consistent.

---

## Data & Log Storage

FinanceTracker stores your local SQLite database (`finance.db`) and rolling logs (`logs/financetracker.log`) in your platform's user data folder:

| OS | Location |
|---|---|
| **Windows** | `%LOCALAPPDATA%\FinanceTracker\` |
| **macOS** | `~/Library/Application Support/FinanceTracker/` |
| **Linux** | `~/.local/share/FinanceTracker/` (or `$XDG_DATA_HOME/FinanceTracker/`) |

---

## Building from Source

### Prerequisites
- **Java 17+** (JDK 17 or newer)
- **Maven 3.8+**

### Commands
```bash
# Run all unit tests (JUnit 5)
mvn test

# Build the standalone runnable fat JAR (target/FinanceTracker.jar)
mvn package

# Run the packaged JAR
java -jar target/FinanceTracker.jar
```

---

## Tech Stack

- **Java 17** & **Maven** (`maven-shade-plugin`, `maven-surefire-plugin`)
- **UI**: Java Swing, [FlatLaf](https://www.formdev.com/flatlaf/), [MigLayout](https://www.miglayout.com/), [LGoodDatePicker](https://github.com/LGoodDatePicker/LGoodDatePicker), [Ikonli](https://kordamp.org/ikonli/) (Material Design 2)
- **Charts**: [JFreeChart](https://www.jfree.org/jfreechart/)
- **Database**: [SQLite JDBC](https://github.com/xerial/sqlite-jdbc)
- **Logging**: [Logback](https://logback.qos.ch/) / SLF4J
- **Testing**: JUnit 5 (115 unit tests covering `Money`, `Profile`, and `Transaction`)
