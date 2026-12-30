package com.zeeshan.policy;

import com.zeeshan.policy.DemoBank.Account;
import com.zeeshan.policy.DemoBank.Transaction;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

/**
 * Answers requests about the customer's own accounts. Plain code: no AI model sees this data.
 */
@Component
class BankingDesk {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
    private static final Pattern AMOUNT = Pattern.compile("(\\d[\\d,]*)\\s*(k\\b|thousand)?");
    private static final Pattern TERM = Pattern.compile("(\\d{1,2})\\s*(year|yr|month)s?");

    private static final Pattern ONLY_A_DAY = Pattern.compile(
            "(?i)(?:(?:and|what about|how about) )?(?:today|yesterday)\\W*");

    // Keep these in line with policies/loans.txt and policies/credit-cards.txt.
    private static final double LOAN_RATE = 5.99;
    private static final int LOAN_MAX_MONTHS = 48;
    private static final int LOAN_MAX_SALARIES = 20;

    private final DemoBank bank;

    BankingDesk(DemoBank bank) {
        this.bank = bank;
    }

    /**
     * True when the message is only a period, for example the reply to "Which dates?".
     */
    boolean isOnlyAPeriod(String text) {
        if (ONLY_A_DAY.matcher(text.strip()).matches()) return true;
        try {
            var rest = text.toLowerCase().replaceAll("[^a-z]+", " ").strip().split(" ");
            return rest.length <= 6 && DateRangeParser.parse(text, bank.today()).isPresent();
        } catch (DateTimeException e) {
            return true; // such as "31 feb": the statement reply explains the problem
        }
    }

    Answer answer(Intent intent, String text) {
        return switch (intent) {
            case BALANCE -> balance();
            case STATEMENT -> statement(text);
            case TRANSACTIONS -> transactions();
            case SPENDING -> spending(text);
            case PURCHASES -> purchases(text);
            case SALARY -> salary();
            case CREDIT_CARD -> creditCards();
            case CARD_DETAILS -> cardDetails();
            case LOAN -> loan(text);
            case MANAGER -> manager(text);
            case BLOCK_CARD -> blockCard();
            case ACCOUNT_DETAILS -> accountDetails();
            case TRANSFER -> transfer();
            case HELP -> help();
            case POLICY -> throw new IllegalArgumentException("Policy questions are answered with RAG");
        };
    }

    private Answer balance() {
        var accounts = List.of(Account.values()).stream()
                .map(a -> new Card.AccountLine(a.title, a.number, bank.balance(a))).toList();
        var total = accounts.stream().map(Card.AccountLine::balance).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Answer.of("You have " + money(bank.balance(Account.SALARY)) + " in your salary account.",
                new Card.Balance(accounts, total, DemoBank.CARD_OUTSTANDING),
                "Show my recent transactions", "Where did my money go this month?", "Download a statement");
    }

    private Answer statement(String text) {
        var account = text.toLowerCase().contains("saving") ? Account.SAVINGS : Account.SALARY;
        Optional<DateRange> asked;
        try {
            asked = DateRangeParser.parse(text, bank.today());
        } catch (DateTimeException e) {
            return askForDates("One of those dates doesn’t exist. Write the day first, like 3 Feb 2021, or pick the dates here.");
        }
        if (asked.isEmpty()) {
            return askForDates("Which period do you need? Pick the dates, or type something like “3 Feb to 9 June 2021”.");
        }
        var wanted = asked.get();
        if (wanted.to().isBefore(DemoBank.OPENED) || wanted.from().isAfter(bank.today())) {
            return askForDates("I have no records for those dates. Your account opened on "
                    + DAY.format(DemoBank.OPENED) + ".");
        }
        var range = clamp(wanted);
        var note = range.equals(wanted) ? "" : " I shortened the period to the dates we have records for.";
        var items = bank.transactions(account, range);
        var opening = bank.balanceBefore(account, range.from());
        var in = sum(items.stream().filter(t -> t.amount().signum() > 0).toList());
        var out = sum(items.stream().filter(t -> t.amount().signum() < 0).toList()).negate();
        var url = "/statements?account=" + account + "&from=" + range.from() + "&to=" + range.to() + "&format=";
        return Answer.of("Your " + account.title.toLowerCase() + " statement from " + DAY.format(range.from())
                        + " to " + DAY.format(range.to()) + " is ready." + note,
                new Card.Statement(account.title + " " + account.number, range.from(), range.to(), items.size(),
                        opening, in, out, opening.add(in).subtract(out), url + "pdf", url + "csv"),
                "Statement for last month", "Savings statement for this year");
    }

    DateRange clamp(DateRange range) {
        return new DateRange(
                range.from().isBefore(DemoBank.OPENED) ? DemoBank.OPENED : range.from(),
                range.to().isAfter(bank.today()) ? bank.today() : range.to());
    }

    private Answer askForDates(String message) {
        return Answer.of(message, new Card.StatementForm(DemoBank.OPENED, bank.today()),
                "Statement for last month", "Statement for last 3 months", "Statement for last year");
    }

    private Answer transactions() {
        var items = bank.transactions(Account.SALARY).reversed().stream().limit(8)
                .map(t -> new Card.Item(t.date(), t.description(), t.amount())).toList();
        return Answer.of("Here are the latest transactions on your salary account.", new Card.Transactions(items),
                "Where did my money go this month?", "Download a statement");
    }

    private Answer spending(String text) {
        var today = bank.today();
        var range = new DateRange(today.withDayOfMonth(1), today);
        try {
            range = DateRangeParser.parse(text, today).map(this::clamp).filter(r -> !r.from().isAfter(r.to()))
                    .orElse(range);
        } catch (DateTimeException e) {
            // Not a real date: show this month.
        }
        var spent = bank.transactions(Account.SALARY, range).stream()
                .filter(t -> t.amount().signum() < 0 && !t.category().equals("Savings")).toList();
        var categories = spent.stream().collect(Collectors.groupingBy(Transaction::category)).entrySet().stream()
                .map(e -> new Card.Category(e.getKey(), sum(e.getValue()).negate()))
                .sorted((a, b) -> b.amount().compareTo(a.amount())).toList();
        var total = sum(spent).negate();
        return Answer.of("You spent " + money(total) + " from " + DAY.format(range.from()) + " to "
                        + DAY.format(range.to()) + ". Transfers to your own savings are not counted.",
                new Card.Spending(total, categories),
                "How much did I spend last month?", "Show my recent transactions");
    }

    private Answer purchases(String typed) {
        var text = Spelling.fix(typed).toLowerCase();
        var today = bank.today();
        var range = new DateRange(today, today);
        var when = "today";
        try {
            var asked = DateRangeParser.parse(text, today).map(this::clamp).filter(r -> !r.from().isAfter(r.to()));
            if (asked.isPresent()) {
                range = asked.get();
                when = "from " + DAY.format(range.from()) + " to " + DAY.format(range.to());
            } else if (text.contains("yesterday")) {
                range = new DateRange(today.minusDays(1), today.minusDays(1));
                when = "yesterday";
            }
        } catch (DateTimeException e) {
            // Not a real date: show today.
        }
        // Only one card named: count only that card.
        boolean credit = text.contains("credit");
        boolean debit = text.contains("debit");
        var items = bank.purchases(range).stream()
                .filter(p -> credit == debit || p.credit() == credit).toList();
        var shops = items.stream().collect(Collectors.groupingBy(DemoBank.Purchase::shop)).entrySet().stream()
                .map(e -> new Card.Shop(e.getKey(), e.getValue().size(),
                        e.getValue().getFirst().credit() ? "Credit card" : "Debit card", total(e.getValue())))
                .sorted((a, b) -> b.amount().compareTo(a.amount())).toList();
        if (shops.isEmpty()) {
            return Answer.of("I see no card payments in shops " + when + ".", null, "Show my recent transactions");
        }
        var both = credit != debit ? "" : " That is " + money(total(items.stream().filter(DemoBank.Purchase::credit).toList()))
                + " by credit card and " + money(total(items.stream().filter(p -> !p.credit()).toList())) + " by debit card.";
        return Answer.of("You spent " + money(total(items)) + " " + when + " in " + shops.size()
                        + (shops.size() == 1 ? " shop." : " shops.") + both,
                new Card.Purchases(total(items), shops),
                "What about yesterday?", "How much did I spend in shops this month?");
    }

    private static BigDecimal total(List<DemoBank.Purchase> items) {
        return items.stream().map(DemoBank.Purchase::amount).reduce(new BigDecimal("0.00"), BigDecimal::add);
    }

    private Answer salary() {
        var last = bank.salaryPayments().getLast();
        var next = last.date().plusMonths(1);
        return Answer.of("Your last salary of " + money(last.amount()) + " arrived on " + DAY.format(last.date()) + ".",
                new Card.Details(List.of(
                        new Card.Row("From", DemoBank.EMPLOYER),
                        new Card.Row("Amount", money(last.amount())),
                        new Card.Row("Arrived", DAY.format(last.date())),
                        new Card.Row("Next one expected", DAY.format(next))), null),
                "How do I get a salary transfer letter?", "How much loan can I get?", "I want a credit card");
    }

    private Answer creditCards() {
        int salary = bank.salary().intValue();
        var offers = List.of(
                offer("Komorebi Leaf", "1% cashback on everything", 0, 5_000, salary),
                offer("Komorebi Glow", "3% cashback on groceries and fuel", 300, 12_000, salary),
                offer("Komorebi Signature", "Airport lounges and travel cover", 900, 25_000, salary));
        return Answer.of("Your salary of " + money(bank.salary()) + " a month meets the salary rule for "
                        + offers.stream().filter(Card.CreditCardOffer::eligible).count()
                        + " of our cards. The bank still makes the final decision.",
                new Card.CreditCards(offers),
                "What documents do I need for a credit card?", "Show my credit card bill");
    }

    private static Card.CreditCardOffer offer(String name, String benefit, int fee, int minimumSalary, int salary) {
        return new Card.CreditCardOffer(name, benefit, fee, minimumSalary, salary >= minimumSalary);
    }

    private Answer cardDetails() {
        var today = bank.today();
        var due = today.getDayOfMonth() <= 10 ? today.withDayOfMonth(10) : today.plusMonths(1).withDayOfMonth(10);
        var minimum = DemoBank.CARD_OUTSTANDING.multiply(new BigDecimal("0.05")).setScale(2, RoundingMode.HALF_UP);
        // The 3% and the 200 AED come from policies/credit-cards.txt.
        return Answer.of("Pay the full " + money(DemoBank.CARD_OUTSTANDING) + " by " + DAY.format(due)
                        + " and you pay no interest. If you pay only the minimum of " + money(minimum)
                        + ", there is no late fee, but interest is 3% a month.",
                new Card.Details(List.of(
                        new Card.Row("Card", "Komorebi Leaf •••• 9034"),
                        new Card.Row("Amount owed", money(DemoBank.CARD_OUTSTANDING)),
                        new Card.Row("Minimum payment", money(minimum)),
                        new Card.Row("Due date", DAY.format(due)),
                        new Card.Row("Late payment fee", "200 AED"),
                        new Card.Row("Credit limit", money(DemoBank.CARD_LIMIT)),
                        new Card.Row("Left to spend", money(DemoBank.CARD_LIMIT.subtract(DemoBank.CARD_OUTSTANDING)))),
                        null),
                "What does taking cash with a credit card cost?", "I lost my card");
    }

    private Answer loan(String text) {
        int max = bank.salary().intValue() * LOAN_MAX_SALARIES;
        int months = LOAN_MAX_MONTHS;
        var withoutTerm = text.toLowerCase();
        var term = TERM.matcher(withoutTerm);
        if (term.find()) {
            months = Integer.parseInt(term.group(1)) * (term.group(2).equals("month") ? 1 : 12);
            withoutTerm = term.replaceFirst(" ");
        }
        long amount = 100_000;
        var typed = AMOUNT.matcher(withoutTerm);
        if (typed.find()) {
            var digits = typed.group(1).replace(",", "");
            amount = digits.length() > 9 ? max : Long.parseLong(digits) * (typed.group(2) == null ? 1 : 1_000);
        }
        // Same steps as the sliders: thousands and half years.
        int shownAmount = (int) Math.clamp(Math.round(amount / 1_000.0) * 1_000, 5_000, max);
        int shownMonths = Math.clamp((int) Math.round(months / 6.0) * 6, 6, LOAN_MAX_MONTHS);
        return Answer.of("Based on your salary, you could ask for up to " + money(BigDecimal.valueOf(max))
                        + ". Move the sliders to see the monthly payment. This is an estimate, not an offer.",
                new Card.Loan(shownAmount, shownMonths, max, LOAN_MAX_MONTHS, LOAN_RATE,
                        bank.salary().divide(BigDecimal.TWO, 2, RoundingMode.DOWN)),
                "What documents do I need for a loan?", "Can I repay my loan early?");
    }

    private Answer manager(String text) {
        var reply = IntentMatcher.asksGender(text)
                ? "Your relationship manager, Ms Sara Nasser, is a woman. You can ask for a call back from her."
                : "Your relationship manager is Ms Sara Nasser. You can also ask for a call back.";
        return Answer.of(reply,
                new Card.Contact("Ms Sara Nasser", "Relationship manager", "800-KOMOREBI",
                        "sara.nasser@komorebi.example", "Monday to Friday, 8 am to 5 pm"),
                "What are the branch opening hours?", "How do I make a complaint?");
    }

    private Answer blockCard() {
        return new Answer("Block the card now so nobody can use it. A replacement costs 75 AED and arrives in 3 working days.",
                List.of("cards.txt"),
                new Card.Details(List.of(
                        new Card.Row("Card", "Komorebi Leaf •••• 9034")),
                        new Card.Action("Block this card", Card.RequestType.BLOCK_CARD)),
                List.of("Show my recent transactions", "How do I report a payment I don’t recognise?"));
    }

    private Answer accountDetails() {
        var rows = List.of(Account.values()).stream().map(a -> new Card.Row(a.title + " IBAN", a.iban)).toList();
        return Answer.of("Here are your account details, " + DemoBank.CUSTOMER + ".", new Card.Details(rows, null),
                "Show my balance", "Download a statement");
    }

    private Answer transfer() {
        return new Answer("I can’t send money from this chat. Use Transfers in the app. You can send up to 50,000 AED "
                + "a day, and anything above 20,000 AED needs a one-time password.",
                List.of("transfers.txt"), null,
                List.of("Show my balance", "How long does an international transfer take?"));
    }

    private Answer help() {
        return Answer.of("Hello " + DemoBank.CUSTOMER.split(" ")[0] + ". I can show your balance, spending and salary, "
                        + "prepare statements, help with cards and loans, and answer questions about our policies.",
                null, "Show my balance", "I need a statement", "I want a credit card", "Who is my relationship manager?");
    }

    private static BigDecimal sum(List<Transaction> items) {
        return items.stream().map(Transaction::amount).reduce(new BigDecimal("0.00"), BigDecimal::add);
    }

    static String money(BigDecimal amount) {
        boolean whole = amount.stripTrailingZeros().scale() <= 0;
        return String.format(Locale.ENGLISH, whole ? "%,.0f AED" : "%,.2f AED", amount);
    }
}
