package com.zeeshan.policy;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IntentMatcherTests {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            balance                                             | BALANCE
            my balence pls                                      | BALANCE
            how much money do i have                            | BALANCE
            i want my statments from 3 feb to 9june 2021        | STATEMENT
            download statement                                  | STATEMENT
            i want creadit card                                 | CREDIT_CARD
            apply for a new card                                | CREDIT_CARD
            whats my relation manager contact                   | MANAGER
            she is male or female                               | MANAGER
            relationship manager geneder                        | MANAGER
            i want to talk to a human                           | MANAGER
            did my salery come                                  | SALARY
            loan of 50000 for 3 years                           | LOAN
            how much loan can i get                             | LOAN
            show my last 5 transactions                         | TRANSACTIONS
            where did i spend this month                        | SPENDING
            How much did I spend last month?                    | SPENDING
            Where did my money go this month?                   | SPENDING
            where did my money go last month                    | SPENDING
            how much money have i got                           | BALANCE
            show my credit card bill                            | CARD_DETAILS
            credit card due date                                | CARD_DETAILS
            tillw hen can i pay to avoid interest               | CARD_DETAILS
            till when can i pay to avoid intrest                | CARD_DETAILS
            credt crd duedate                                   | CARD_DETAILS
            wats the last date to pay                           | CARD_DETAILS
            how much credit is left                             | CARD_DETAILS
            minimum paymnt                                      | CARD_DETAILS
            blance                                              | BALANCE
            chek my bal                                         | BALANCE
            i need a lon                                        | LOAN
            sallary cam or not                                  | SALARY
            downlod my statmnt                                  | STATEMENT
            wat is the transfr limt                             | POLICY
            hey i went to these store stoday how much did i spent toady and across how many shop[s | PURCHASES
            Hey, I went to these stores today. How much did I spend and across how many shops?     | PURCHASES
            how much did i swipe on my credit card today        | PURCHASES
            how much did i spend yesterday                      | PURCHASES
            I lost my card. What should I do?                   | BLOCK_CARD
            what is my iban                                     | ACCOUNT_DETAILS
            send 500 to my brother                              | TRANSFER
            Hello                                               | HELP
            What is the daily transfer limit?                   | POLICY
            How much does a replacement card cost?              | POLICY
            What does taking cash with a credit card cost?      | POLICY
            What is the daily ATM withdrawal limit?             | POLICY
            What is the minimum balance?                        | POLICY
            How long does a failed transfer refund take?        | POLICY
            When do I need a one-time password?                 | POLICY
            What is the late payment fee?                       | POLICY
            What documents do I need for a credit card?         | POLICY
            How do I get a salary transfer letter?              | POLICY
            Can I repay my loan early?                          | POLICY
            What are the branch opening hours?                  | POLICY
            the shop took the payment twice                     | POLICY
            my card was charged twice                           | POLICY
            How do I make a complaint?                          | POLICY
            How do I report a payment I don’t recognise?        | POLICY
            i resigned from my job what happens to my loan      | POLICY
            """)
    void recognises(String text, Intent expected) {
        assertThat(IntentMatcher.match(text)).contains(expected);
    }

    @Test
    void leavesTheRestToTheModel() {
        assertThat(IntentMatcher.match("someone nicked my wallet")).isEmpty();
        assertThat(IntentMatcher.match("can i call him today")).isEmpty();
        assertThat(IntentMatcher.match("12345")).isEmpty();
    }
}
