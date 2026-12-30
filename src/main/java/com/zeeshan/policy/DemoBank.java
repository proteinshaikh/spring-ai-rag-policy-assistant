package com.zeeshan.policy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * One invented customer with an invented history. It replaces the core banking system of a real
 * bank. The same day always gives the same data, because the random numbers have a fixed seed.
 */
@Component
class DemoBank {

    static final String CUSTOMER = "Adam Karim";
    static final String EMPLOYER = "Sample Trading LLC";
    static final LocalDate OPENED = LocalDate.of(2019, 1, 1);
    static final int PAYDAY = 25;
    static final BigDecimal CARD_LIMIT = new BigDecimal("40000.00");
    static final BigDecimal CARD_OUTSTANDING = new BigDecimal("6240.75");

    /**
     * Money in is positive, money out is negative.
     */
    record Transaction(LocalDate date, String description, String category, BigDecimal amount, BigDecimal balance) {
    }

    /**
     * A card payment in a shop.
     */
    record Purchase(LocalDate date, String shop, boolean credit, BigDecimal amount) {
    }

    // "AE00" can never be a valid IBAN, so these cannot match a real account.
    enum Account {
        SALARY("Salary account", "•••• 4821", "AE00 0000 0000 0000 0004 821"),
        SAVINGS("Savings account", "•••• 7350", "AE00 0000 0000 0000 0007 350");

        final String title;
        final String number;
        final String iban;

        Account(String title, String number, String iban) {
            this.title = title;
            this.number = number;
            this.iban = iban;
        }
    }

    private record History(LocalDate day, List<Transaction> salary, List<Transaction> savings) {
    }

    private static final List<String> GROCERIES = List.of("Corner Market", "Fresh Basket", "Palm Grocers");
    private static final List<String> DINING = List.of("Karak Corner", "Noodle House", "Olive Table");
    private static final List<String> TRANSPORT = List.of("Fuel station", "Metro top-up", "City taxi");
    private static final List<String> SHOPPING = List.of("Home & Co", "Book Nook", "Style Street");

    private static final List<String> CREDIT_CARD_SHOPS = List.of("City Pharmacy", "Burger Yard", "Pixel Electronics",
            "Date & Honey", "Green Garden Cafe", "Sports Corner", "Little Bookshop", "Sweet Bakery");
    private static final Set<String> SHOP_CATEGORIES = Set.of("Groceries", "Dining", "Transport", "Shopping", "Travel");

    private final Clock clock;
    private volatile History history;

    @Autowired
    DemoBank() {
        // A cloud server runs on UTC. The customer lives in the UAE, so "today" must be the UAE day.
        this(Clock.system(ZoneId.of("Asia/Dubai")));
    }

    DemoBank(Clock clock) {
        this.clock = clock;
    }

    LocalDate today() {
        return LocalDate.now(clock);
    }

    /**
     * Oldest first.
     */
    List<Transaction> transactions(Account account) {
        var current = history;
        if (current == null || !current.day().equals(today())) {
            history = current = generate(today());
        }
        return account == Account.SALARY ? current.salary() : current.savings();
    }

    List<Transaction> transactions(Account account, DateRange range) {
        return transactions(account).stream()
                .filter(t -> !t.date().isBefore(range.from()) && !t.date().isAfter(range.to())).toList();
    }

    BigDecimal balance(Account account) {
        return transactions(account).getLast().balance();
    }

    BigDecimal balanceBefore(Account account, LocalDate day) {
        return transactions(account).stream().filter(t -> t.date().isBefore(day))
                .reduce((_, last) -> last).map(Transaction::balance).orElse(new BigDecimal("0.00"));
    }

    BigDecimal salary() {
        return salaryPayments().getLast().amount();
    }

    List<Transaction> salaryPayments() {
        return transactions(Account.SALARY).stream().filter(t -> t.category().equals("Salary")).toList();
    }

    /**
     * Payments with both cards. The debit card takes money from the salary account. Credit card
     * payments are separate, because that money only leaves the account when the bill is paid.
     */
    List<Purchase> purchases(DateRange range) {
        var result = new ArrayList<Purchase>();
        for (var t : transactions(Account.SALARY, range)) {
            if (SHOP_CATEGORIES.contains(t.category())) {
                result.add(new Purchase(t.date(), t.description(), false, t.amount().negate()));
            }
        }
        for (var day = range.from(); !day.isAfter(range.to()); day = day.plusDays(1)) {
            var random = new Random(day.toEpochDay() * 31);
            var shops = new ArrayList<>(CREDIT_CARD_SHOPS);
            int visits = 2 + random.nextInt(2);
            for (int i = 0; i < visits; i++) {
                result.add(new Purchase(day, shops.remove(random.nextInt(shops.size())), true,
                        BigDecimal.valueOf(random.nextInt(800, 6_000), 2)));
            }
        }
        return result;
    }

    private static History generate(LocalDate today) {
        var salary = new ArrayList<Transaction>();
        var savings = new ArrayList<Transaction>();
        add(salary, OPENED, "Opening deposit", "Deposit", 30_000);
        for (var month = YearMonth.from(OPENED); !month.atDay(1).isAfter(today); month = month.plusMonths(1)) {
            var random = new Random(month.getYear() * 100L + month.getMonthValue());
            int years = month.getYear() - OPENED.getYear();
            int saved = 1_000 + 300 * years;

            add(salary, month.atDay(1), "Rent", "Home", -(3_500 + 450 * years));
            add(salary, month.atDay(2), "Transfer to savings", "Savings", -saved);
            add(savings, month.atDay(2), "Transfer from salary account", "Savings", saved);
            add(salary, month.atDay(3), "Family support transfer", "Family", -(1_500 + 150 * years));
            add(salary, month.atDay(5), "Electricity and water", "Bills", -spend(random, 350, 650));
            add(salary, month.atDay(7), "Mobile and internet", "Bills", -389);
            add(salary, month.atDay(10), "Credit card payment", "Credit card", -spend(random, 1_200, 2_400));
            for (int day : new int[]{4, 11, 18, 26}) {
                add(salary, month.atDay(day), pick(random, GROCERIES), "Groceries", -spend(random, 120, 450));
            }
            for (int day : new int[]{9, 16, 27}) {
                add(salary, month.atDay(day), pick(random, DINING), "Dining", -spend(random, 45, 240));
            }
            for (int day : new int[]{8, 21}) {
                add(salary, month.atDay(day), pick(random, TRANSPORT), "Transport", -spend(random, 60, 200));
            }
            add(salary, month.atDay(14), "ATM withdrawal", "Cash", -500);
            add(salary, month.atDay(20), pick(random, SHOPPING), "Shopping", -spend(random, 100, 500));
            for (int day = 1; day <= month.lengthOfMonth(); day++) {
                var daily = new Random(month.atDay(day).toEpochDay());
                add(salary, month.atDay(day), "Morning Coffee", "Dining", -spend(daily, 5, 15));
            }
            if (month.getMonthValue() == 7) {
                add(salary, month.atDay(12), "Holiday flights", "Travel", -spend(random, 4_500, 6_500));
            }
            add(salary, month.atDay(PAYDAY), "Salary from " + EMPLOYER, "Salary", 12_000 + 1_000 * years);
        }
        return new History(today, withBalances(salary, today), withBalances(savings, today));
    }

    private static void add(List<Transaction> list, LocalDate date, String description, String category, double amount) {
        list.add(new Transaction(date, description, category,
                BigDecimal.valueOf(Math.round(amount * 100), 2), null));
    }

    private static double spend(Random random, int least, int most) {
        return random.nextInt(least * 100, most * 100) / 100.0;
    }

    private static String pick(Random random, List<String> names) {
        return names.get(random.nextInt(names.size()));
    }

    private static List<Transaction> withBalances(List<Transaction> list, LocalDate today) {
        var sorted = list.stream().filter(t -> !t.date().isAfter(today))
                .sorted(Comparator.comparing(Transaction::date)).toList();
        var result = new ArrayList<Transaction>();
        var balance = BigDecimal.ZERO;
        for (var t : sorted) {
            balance = balance.add(t.amount());
            result.add(new Transaction(t.date(), t.description(), t.category(), t.amount(), balance));
        }
        return List.copyOf(result);
    }
}
