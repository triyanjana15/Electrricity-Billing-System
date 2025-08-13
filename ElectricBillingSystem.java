import java.io.*;
import java.time.*;
import java.util.*;

public class ElectricBillingSystem {

    static final String CUSTOMERS_FILE = "customers.csv";
    static final String BILLS_FILE = "bills.csv";

    static class Customer {
        String meterNo, name, address;
        Tariff tariff;
        Customer(String m, String n, String a, Tariff t) {
            meterNo = m; name = n; address = a; tariff = t;
        }
        public String toString() {
            return meterNo + " | " + name + " | " + address + " | " + tariff;
        }
    }

    static class Charges {
        double energyCharge, fixedCharge, taxAmount, total;
        Charges(double e, double f, double t) {
            energyCharge = e; fixedCharge = f; taxAmount = t;
            total = round2(e + f + t);
        }
    }

    static class Bill {
        String billId, meterNo, customerName;
        Tariff tariff;
        LocalDate periodStart, periodEnd;
        int previousReading, currentReading, units;
        double energyCharge, fixedCharge, taxAmount, total;
        LocalDate issueDate, dueDate;
        boolean paid;
        Bill(String billId, String meterNo, String customerName, Tariff tariff,
             LocalDate ps, LocalDate pe, int pr, int cr, int units,
             Charges charges, LocalDate issueDate, LocalDate dueDate) {
            this.billId = billId; this.meterNo = meterNo; this.customerName = customerName;
            this.tariff = tariff; this.periodStart = ps; this.periodEnd = pe;
            this.previousReading = pr; this.currentReading = cr; this.units = units;
            this.energyCharge = charges.energyCharge; this.fixedCharge = charges.fixedCharge;
            this.taxAmount = charges.taxAmount; this.total = charges.total;
            this.issueDate = issueDate; this.dueDate = dueDate; this.paid = false;
        }
        public String toString() {
            return billId + " | " + meterNo + " | " + customerName + " | Units: " + units +
                   " | Total: ₹" + total + " | Paid: " + (paid ? "YES" : "NO");
        }
    }

    enum Tariff {
        RESIDENTIAL(new double[]{100, 200, Double.POSITIVE_INFINITY}, new double[]{3,5,7}, 75, 0.05),
        COMMERCIAL(new double[]{100, 300, Double.POSITIVE_INFINITY}, new double[]{4.5,6.5,8.5}, 150, 0.12),
        INDUSTRIAL(new double[]{200, 400, Double.POSITIVE_INFINITY}, new double[]{5,7,9}, 300, 0.18);

        double[] limits, rates;
        double fixedCharge, taxRate;
        Tariff(double[] l, double[] r, double f, double t) {
            limits=l; rates=r; fixedCharge=f; taxRate=t;
        }
        Charges computeCharges(int units) {
            double energy=0; int remaining=units, prevLimit=0;
            for(int i=0;i<limits.length;i++) {
                int cap = (int)(Double.isInfinite(limits[i]) ? Integer.MAX_VALUE : limits[i]);
                int tierUnits = Math.min(remaining, cap - prevLimit);
                if(tierUnits<=0) continue;
                energy += tierUnits * rates[i];
                remaining -= tierUnits; prevLimit = cap;
                if(remaining<=0) break;
            }
            energy = round2(energy);
            double tax = round2((energy + fixedCharge) * taxRate);
            return new Charges(energy, fixedCharge, tax);
        }
    }

    static class ReadingState {
        int lastReading; LocalDate lastDate;
        ReadingState(int r, LocalDate d) { lastReading=r; lastDate=d; }
    }

    static Map<String, Customer> customersByMeter = new LinkedHashMap<>();
    static Map<String, ReadingState> meterState = new HashMap<>();
    static List<Bill> bills = new ArrayList<>();

    public static void main(String[] args) {
        loadCustomers();
        loadBills();

        Scanner sc = new Scanner(System.in);
        while(true) {
            System.out.println("\n1) Add Customer\n2) List Customers\n3) Record Reading\n4) List Bills\n5) Pay Bill\n6) Exit");
            System.out.print("Choice: ");
            switch(sc.nextLine().trim()) {
                case "1" -> {
                    System.out.print("Meter No: "); String m=sc.nextLine();
                    System.out.print("Name: "); String n=sc.nextLine();
                    System.out.print("Address: "); String a=sc.nextLine();
                    Tariff t = pickTariff(sc);
                    addCustomer(m, n, a, t);
                }
                case "2" -> customersByMeter.values().forEach(System.out::println);
                case "3" -> {
                    System.out.print("Meter No: "); String m=sc.nextLine();
                    System.out.print("Current Reading: "); int r=Integer.parseInt(sc.nextLine());
                    LocalDate d = LocalDate.now();
                    recordReading(m, r, d);
                }
                case "4" -> bills.forEach(System.out::println);
                case "5" -> {
                    System.out.print("Bill ID: "); String id=sc.nextLine();
                    payBill(id);
                }
                case "6" -> { saveCustomers(); saveBills(); return; }
                default -> System.out.println("Invalid choice");
            }
        }
    }

    static Tariff pickTariff(Scanner sc) {
        System.out.print("1) RESIDENTIAL 2) COMMERCIAL 3) INDUSTRIAL: ");
        return switch(sc.nextLine().trim()) {
            case "2" -> Tariff.COMMERCIAL;
            case "3" -> Tariff.INDUSTRIAL;
            default -> Tariff.RESIDENTIAL;
        };
    }

    static void addCustomer(String m, String n, String a, Tariff t) {
        if(customersByMeter.containsKey(m)) { System.out.println("Exists"); return; }
        customersByMeter.put(m, new Customer(m,n,a,t));
        saveCustomers();
        System.out.println("Customer added");
    }

    static void recordReading(String m, int current, LocalDate date) {
        Customer c = customersByMeter.get(m);
        if(c==null) { System.out.println("No such customer"); return; }
        ReadingState s = meterState.get(m);
        if(s==null) {
            meterState.put(m, new ReadingState(current,date));
            System.out.println("Baseline reading set");
            return;
        }
        int units = current - s.lastReading;
        if(units<=0) { System.out.println("No consumption"); return; }
        Charges ch = c.tariff.computeCharges(units);
        Bill b = new Bill(UUID.randomUUID().toString(), m, c.name, c.tariff,
                          s.lastDate, date, s.lastReading, current, units,
                          ch, LocalDate.now(), LocalDate.now().plusDays(15));
        bills.add(b);
        s.lastReading=current; s.lastDate=date;
        saveBills();
        System.out.println("Bill generated: " + b);
    }

    static void payBill(String id) {
        for(Bill b : bills) {
            if(b.billId.equals(id)) {
                b.paid=true; saveBills();
                System.out.println("Bill paid"); return;
            }
        }
        System.out.println("Not found");
    }

    static void loadCustomers() {
        try(BufferedReader br = new BufferedReader(new FileReader(CUSTOMERS_FILE))) {
            String line; br.readLine(); // skip header
            while((line=br.readLine())!=null) {
                String[] p=line.split(",");
                customersByMeter.put(p[0], new Customer(p[0],p[1],p[2],Tariff.valueOf(p[3])));
            }
        } catch(IOException ignored) {}
    }

    static void saveCustomers() {
        try(PrintWriter pw = new PrintWriter(new FileWriter(CUSTOMERS_FILE))) {
            pw.println("meterNo,name,address,tariff");
            for(Customer c: customersByMeter.values()) {
                pw.println(c.meterNo + "," + c.name + "," + c.address + "," + c.tariff);
            }
        } catch(IOException e) { e.printStackTrace(); }
    }

    static void loadBills() {
        try(BufferedReader br = new BufferedReader(new FileReader(BILLS_FILE))) {
            String line; br.readLine();
            while((line=br.readLine())!=null) {
                String[] p=line.split(",");
                Bill b = new Bill(p[0], p[1], p[2], Tariff.valueOf(p[3]),
                                  LocalDate.parse(p[4]), LocalDate.parse(p[5]),
                                  Integer.parseInt(p[6]), Integer.parseInt(p[7]), Integer.parseInt(p[8]),
                                  new Charges(Double.parseDouble(p[9]), Double.parseDouble(p[10]), Double.parseDouble(p[11])),
                                  LocalDate.parse(p[13]), LocalDate.parse(p[14]));
                b.total = Double.parseDouble(p[12]);
                b.paid = Boolean.parseBoolean(p[15]);
                bills.add(b);
                meterState.put(p[1], new ReadingState(Integer.parseInt(p[7]), LocalDate.parse(p[5])));
            }
        } catch(IOException ignored) {}
    }

    static void saveBills() {
        try(PrintWriter pw = new PrintWriter(new FileWriter(BILLS_FILE))) {
            pw.println("billId,meterNo,customerName,tariff,periodStart,periodEnd,prevReading,currentReading,units,energyCharge,fixedCharge,taxAmount,total,issueDate,dueDate,paid");
            for(Bill b: bills) {
                pw.println(String.join(",", b.billId, b.meterNo, b.customerName, b.tariff.name(),
                                        b.periodStart.toString(), b.periodEnd.toString(),
                                        String.valueOf(b.previousReading), String.valueOf(b.currentReading),
                                        String.valueOf(b.units), String.valueOf(b.energyCharge),
                                        String.valueOf(b.fixedCharge), String.valueOf(b.taxAmount),
                                        String.valueOf(b.total), b.issueDate.toString(),
                                        b.dueDate.toString(), String.valueOf(b.paid)));
            }
        } catch(IOException e) { e.printStackTrace(); }
    }

    static double round2(double v) { return Math.round(v*100.0)/100.0; }
}
