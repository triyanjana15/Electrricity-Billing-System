# ⚡ Electricity Billing System (Java)

A simple console-based **Electricity Billing System** written in Java that manages customers, meter readings, and bill generation. The system calculates charges based on slab rates, fixed fees, and taxes, then stores all data in CSV files for persistence.

---

## 📌 Features
- Add, view, and manage customer records.
- Record monthly meter readings.
- Generate electricity bills with charges, taxes, and due dates.
- Track payment status.
- Store all data in **CSV files** for easy editing and backup.

---

## 🛠️ Tech Stack
- **Java** (Core Java, File I/O)
- **CSV File Storage** (No database required)

---

## 📂 Project Structure
- ElectricBillingSystem.java # Main application
- customers.csv # Stores customer details
- readings.csv # Stores meter readings
- bills.csv # Stores generated bills


---

## 🚀 How to Run
1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/electricity-billing-system.git
   cd electricity-billing-system
   
## Compile the program
- javac ElectricBillingSystem.java
- Run the program
- java ElectricBillingSystem

## 💻 Sample Output

⚡ Electricity Billing System
1) Add Customer
2) List Customers
3) Record Meter Reading
4) Generate Bill
5) View Bills
6) Pay Bill
7) Exit
- Enter your choice: 1
- Enter Meter Number: 1001
- Enter Name: John Doe
- Enter Address: Main Street
- Enter Tariff: Domestic
- Customer added successfully!
