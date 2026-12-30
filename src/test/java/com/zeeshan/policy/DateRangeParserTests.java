package com.zeeshan.policy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DateTimeException;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class DateRangeParserTests {

    private static final LocalDate TODAY = LocalDate.of(2026, 5, 20);

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            i want my statments from 3 feb to 9june 2021. st. | 2021-02-03 | 2021-06-09
            3rd of febuary 2021 till 9th June 2021            | 2021-02-03 | 2021-06-09
            Feb 3 to June 9, 2021                             | 2021-02-03 | 2021-06-09
            3-feb-2021 - 9-jun-2021                           | 2021-02-03 | 2021-06-09
            03/02/2021 to 09/06/2021                          | 2021-02-03 | 2021-06-09
            3.2.21 to 9.6.21                                  | 2021-02-03 | 2021-06-09
            2021-02-03 to 2021-06-09                          | 2021-02-03 | 2021-06-09
            9 june 2021 to 3 feb 2021                         | 2021-02-03 | 2021-06-09
            3 nov to 9 jan 2021                               | 2020-11-03 | 2021-01-09
            3 nov 2020 to 9 jan                               | 2020-11-03 | 2021-01-09
            3 nov to 9 jan                                    | 2025-11-03 | 2026-01-09
            march 2024                                        | 2024-03-01 | 2024-03-31
            jan to mar 2024                                   | 2024-01-01 | 2024-03-31
            may i have the statement for december             | 2025-12-01 | 2025-12-31
            since 1 april                                     | 2026-04-01 | 2026-05-20
            last 3 months                                     | 2026-02-20 | 2026-05-20
            last six months                                   | 2025-11-20 | 2026-05-20
            last month                                        | 2026-04-01 | 2026-04-30
            this year                                         | 2026-01-01 | 2026-05-20
            statement 2022                                    | 2022-01-01 | 2022-12-31
            """)
    void understands(String text, LocalDate from, LocalDate to) {
        assertThat(DateRangeParser.parse(text, TODAY)).contains(new DateRange(from, to));
    }

    @ParameterizedTest
    @ValueSource(strings = {"i want my statement", "may i have my statement", "loan of 50000", "manager"})
    void findsNoPeriod(String text) {
        assertThat(DateRangeParser.parse(text, TODAY)).isEmpty();
    }

    @Test
    void refusesADayThatDoesNotExist() {
        assertThatThrownBy(() -> DateRangeParser.parse("1 feb to 31 feb 2021", TODAY))
                .isInstanceOf(DateTimeException.class);
    }
}
