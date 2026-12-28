package com.zeeshan.policy;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class SpellingTests {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            tillw hen can i pay       | till when can i pay
            credt crd duedate         | credit card due date
            wat is teh intrest rate?  | what is teh interest rate?
            state ment 9june 2021     | statement 9june 2021
            cheqe book                | cheque book
            """)
    void repairs(String typed, String fixed) {
        assertThat(Spelling.fix(typed)).isEqualTo(fixed);
    }

    @ParameterizedTest
    @ValueSource(strings = {"how do i change my mobile number", "how do i fix my car", "my wallet was taken",
            "Statement from 2021-02-03 to 2021-06-09", "What are the branch opening hours?",
            "who won the world cup", "write me a poem about cats", "she is male or female"})
    void leavesCorrectTextAlone(String text) {
        assertThat(Spelling.fix(text)).isEqualTo(text);
    }
}
