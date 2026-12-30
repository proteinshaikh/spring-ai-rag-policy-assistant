package com.zeeshan.policy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class AnswerCheckTests {

    private static final List<String> RULES = List.of(
            "Personal loan policy. The fee is 1% of the remaining amount, at most 10,000 AED.");

    @Test
    void keepsAnAnswerWithTheRightNumbers() {
        assertThat(AnswerCheck.verified("Fee?", "It is 1%, up to 10000 AED.", RULES))
                .isEqualTo("It is 1%, up to 10000 AED.");
    }

    @Test
    void replacesAnAnswerWithAWrongNumber() {
        assertThat(AnswerCheck.verified("Fee?", "It is 1%, up to 10,001 AED.", RULES))
                .isEqualTo("Our policy says: The fee is 1% of the remaining amount, at most 10,000 AED.");
    }

    @Test
    void leavesOutTheTitle() {
        assertThat(AnswerCheck.verified("Fee?", "Personal loan policy. The fee is 1%.", RULES)).isEqualTo("The fee is 1%.");
    }

    @Test
    void replacesARepeatedQuestion() {
        assertThat(AnswerCheck.verified("loan fee", "Loan fee", RULES)).startsWith("Our policy says");
    }

    @Test
    void saysUnknownWhenNoRuleMatches() {
        assertThat(AnswerCheck.verified("Who won?", "Brazil", List.of())).isEqualTo(AnswerCheck.UNKNOWN);
    }
}
