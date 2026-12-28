package com.zeeshan.policy;

import static org.assertj.core.api.Assertions.assertThat;

import com.zeeshan.policy.DemoBank.Account;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class DemoBankTests {

    private static final LocalDate TODAY = LocalDate.of(2026, 5, 20);
    private final DemoBank bank = new DemoBank(
            Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    private final BankingDesk desk = new BankingDesk(bank);

    @ParameterizedTest
    @EnumSource(Account.class)
    void historyIsBelievable(Account account) {
        assertThat(bank.transactions(account)).allSatisfy(t -> {
            assertThat(t.balance()).isNotNegative();
            assertThat(t.date()).isBeforeOrEqualTo(TODAY);
        });
    }

    @Test
    void statementAddsUp() {
        var card = (Card.Statement) desk.answer(Intent.STATEMENT, "statement 3 feb to 9june 2021").card();
        assertThat(card.from()).isEqualTo("2021-02-03");
        assertThat(card.to()).isEqualTo("2021-06-09");
        assertThat(card.count()).isPositive();
        var items = bank.transactions(Account.SALARY, new DateRange(card.from(), card.to()));
        assertThat(card.closing()).isEqualTo(items.getLast().balance());
    }

    @Test
    void statementWithoutUsableDatesAsksForThem() {
        for (var text : new String[] {"statement", "statement 31 feb 2021", "statement 2015", "statement 2030"}) {
            assertThat(desk.answer(Intent.STATEMENT, text).card()).isInstanceOf(Card.StatementForm.class);
        }
    }

    @Test
    void statementIsShortenedToTheRecords() {
        var card = (Card.Statement) desk.answer(Intent.STATEMENT, "statement 2018 to 2030").card();
        assertThat(card.from()).isEqualTo(DemoBank.OPENED);
        assertThat(card.to()).isEqualTo(TODAY);
    }

    @Test
    void loanReadsAmountAndTerm() {
        var card = (Card.Loan) desk.answer(Intent.LOAN, "i need 50k loan for 3 years").card();
        assertThat(card.amount()).isEqualTo(50_000);
        assertThat(card.months()).isEqualTo(36);
        assertThat(((Card.Loan) desk.answer(Intent.LOAN, "loan 999999999999").card()).amount())
                .isEqualTo(card.maxAmount());
    }

    @Test
    void cardReplyGivesTheDateToAvoidInterest() {
        assertThat(desk.answer(Intent.CARD_DETAILS, "due date").answer())
                .contains("6,240.75 AED by 10 June 2026", "no interest", "312.04 AED");
    }

    @Test
    void purchasesAddUpAndCanBeOneCard() {
        var both = (Card.Purchases) desk.answer(Intent.PURCHASES, "how much did i spend today").card();
        var credit = (Card.Purchases) desk.answer(Intent.PURCHASES, "spent today by credit card").card();
        var debit = (Card.Purchases) desk.answer(Intent.PURCHASES, "spent today by debit card").card();
        assertThat(credit.total().add(debit.total())).isEqualByComparingTo(both.total());
        assertThat(credit.shops().size() + debit.shops().size()).isEqualTo(both.shops().size());
        assertThat(credit.shops()).allSatisfy(s -> assertThat(s.card()).isEqualTo("Credit card"));
        assertThat(desk.answer(Intent.PURCHASES, "how much did i spend today").answer())
                .contains("today in " + both.shops().size() + " shops");
    }

    @Test
    void purchasesUnderstandYesterdayAndPeriods() {
        assertThat(desk.answer(Intent.PURCHASES, "what about yesterday?").answer()).contains("yesterday in");
        assertThat(desk.answer(Intent.PURCHASES, "shops last month").answer())
                .contains("from 1 April 2026 to 30 April 2026");
        assertThat(desk.isOnlyAPeriod("What about yesterday?")).isTrue();
        assertThat(desk.isOnlyAPeriod("can i call him today")).isFalse();
    }

    @Test
    void managerGenderIsAnswered() {
        for (var text : new String[] {"she is male or female", "relationship manager geneder"}) {
            assertThat(desk.answer(Intent.MANAGER, text).answer()).contains("is a woman");
        }
        assertThat(desk.answer(Intent.MANAGER, "who is my manager").answer()).doesNotContain("is a woman");
    }

    @Test
    void everyBankingIntentHasAnAnswer() {
        for (var intent : Intent.values()) {
            if (intent != Intent.POLICY) assertThat(desk.answer(intent, "hello").answer()).isNotBlank();
        }
    }
}
