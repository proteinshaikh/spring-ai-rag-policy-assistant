package com.zeeshan.policy;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * A panel shown under a reply. In JSON each one has a "type", which the React page uses to choose
 * a component. Keep frontend/src/types.ts the same.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = Card.Balance.class, name = "balance"),
        @JsonSubTypes.Type(value = Card.Transactions.class, name = "transactions"),
        @JsonSubTypes.Type(value = Card.Spending.class, name = "spending"),
        @JsonSubTypes.Type(value = Card.Purchases.class, name = "purchases"),
        @JsonSubTypes.Type(value = Card.Statement.class, name = "statement"),
        @JsonSubTypes.Type(value = Card.StatementForm.class, name = "statementForm"),
        @JsonSubTypes.Type(value = Card.CreditCards.class, name = "creditCards"),
        @JsonSubTypes.Type(value = Card.Details.class, name = "details"),
        @JsonSubTypes.Type(value = Card.Loan.class, name = "loan"),
        @JsonSubTypes.Type(value = Card.Contact.class, name = "contact")
})
sealed interface Card {

    record AccountLine(String name, String number, BigDecimal balance) {
    }

    record Balance(List<AccountLine> accounts, BigDecimal total, BigDecimal cardOutstanding) implements Card {
    }

    record Item(LocalDate date, String description, BigDecimal amount) {
    }

    record Transactions(List<Item> items) implements Card {
    }

    record Category(String name, BigDecimal amount) {
    }

    record Spending(BigDecimal total, List<Category> categories) implements Card {
    }

    record Shop(String name, int visits, String card, BigDecimal amount) {
    }

    record Purchases(BigDecimal total, List<Shop> shops) implements Card {
    }

    record Statement(String account, LocalDate from, LocalDate to, int count, BigDecimal opening,
                     BigDecimal moneyIn, BigDecimal moneyOut, BigDecimal closing, String pdfUrl,
                     String csvUrl) implements Card {
    }

    record StatementForm(LocalDate earliest, LocalDate latest) implements Card {
    }

    record CreditCardOffer(String name, String benefit, int yearlyFee, int minimumSalary, boolean eligible) {
    }

    record CreditCards(List<CreditCardOffer> offers) implements Card {
    }

    /**
     * Label and value rows, with an optional button that sends a request.
     */
    record Row(String label, String value) {
    }

    record Details(List<Row> rows, Action action) implements Card {
    }

    record Action(String label, RequestType request) {
    }

    record Loan(int amount, int months, int maxAmount, int maxMonths, double yearlyRate,
                BigDecimal maxInstalment) implements Card {
    }

    record Contact(String name, String role, String phone, String email, String hours) implements Card {
    }

    enum RequestType {CREDIT_CARD, LOAN, BLOCK_CARD, CALLBACK}
}
