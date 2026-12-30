package com.zeeshan.policy;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

/**
 * Finds a period in free text, such as "3 feb to 9june 2021", "last 3 months" or "march 2024".
 * Numeric dates are read day first. Throws DateTimeException for a day that does not exist.
 */
final class DateRangeParser {

    private static final List<String> MONTHS = List.of("january", "february", "march", "april", "may",
            "june", "july", "august", "september", "october", "november", "december");
    private static final List<String> NUMBERS = List.of("zero", "one", "two", "three", "four", "five",
            "six", "seven", "eight", "nine", "ten", "eleven", "twelve");

    private static final String MONTH = "(january|february|march|april|may|june|july|august|september"
            + "|october|november|december)";
    private static final String YEAR = "((?:19|20)\\d\\d)";

    private static final Pattern DATE = Pattern.compile(
            "\\b(?<iso>(\\d{4})-(\\d{1,2})-(\\d{1,2}))\\b"
                    + "|\\b(?<dmy>(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{4}|\\d{2}))\\b"
                    + "|\\b(?<dayMonth>(\\d{1,2}) (?:of )?" + MONTH + "(?:[ ,]+" + YEAR + ")?)\\b"
                    + "|\\b(?<monthDay>" + MONTH + " (\\d{1,2})\\b(?:[ ,]+" + YEAR + ")?)\\b"
                    + "|\\b(?<month>" + MONTH + "(?:[ ,]+" + YEAR + ")?)\\b");
    private static final Pattern LAST_N = Pattern.compile(
            "\\b(?:last|past|previous) (\\d{1,3}) (day|week|month|year)s?\\b");
    private static final Pattern ONE_PERIOD = Pattern.compile(
            "\\b(last|past|previous|this|current) (week|month|year)\\b");
    private static final Pattern YEAR_ONLY = Pattern.compile("\\b" + YEAR + "\\b");

    /**
     * A date as typed. The day and the year may be missing.
     */
    private record Part(Integer day, int month, Integer year) {
        LocalDate first(int inYear) {
            return LocalDate.of(inYear, month, day == null ? 1 : day);
        }

        LocalDate last(int inYear) {
            return day == null ? YearMonth.of(inYear, month).atEndOfMonth() : LocalDate.of(inYear, month, day);
        }
    }

    private DateRangeParser() {
    }

    static Optional<DateRange> parse(String input, LocalDate today) {
        var text = tidy(input);
        var parts = new ArrayList<Part>();
        var matcher = DATE.matcher(text);
        while (matcher.find()) {
            // "may i have ..." is not the month of May.
            if (matcher.group().equals("may")
                    && !text.substring(0, matcher.start()).matches(".*\\b(in|for|of|from|to|since|and) $")) {
                continue;
            }
            parts.add(part(matcher.toMatchResult()));
        }
        if (parts.size() >= 2) {
            return Optional.of(between(parts.get(0), parts.get(1), today));
        }
        if (parts.size() == 1) {
            var part = parts.getFirst();
            int year = part.year() != null ? part.year() : latestYear(part, today);
            boolean openEnd = text.matches(".*\\b(since|till now|to now|to date|until now|to today|till today)\\b.*");
            return Optional.of(new DateRange(part.first(year), openEnd ? today : part.last(year)));
        }
        return relative(text, today).or(() -> years(text));
    }

    private static Optional<DateRange> relative(String text, LocalDate today) {
        var lastN = LAST_N.matcher(text);
        if (lastN.find()) {
            int n = Integer.parseInt(lastN.group(1));
            var from = switch (lastN.group(2)) {
                case "day" -> today.minusDays(n);
                case "week" -> today.minusWeeks(n);
                case "month" -> today.minusMonths(n);
                default -> today.minusYears(n);
            };
            return Optional.of(new DateRange(from, today));
        }
        var one = ONE_PERIOD.matcher(text);
        if (one.find()) {
            boolean current = one.group(1).equals("this") || one.group(1).equals("current");
            return Optional.of(switch (one.group(2)) {
                case "week" -> new DateRange(today.minusWeeks(1), today);
                case "month" -> {
                    var month = YearMonth.from(today).minusMonths(1);
                    yield current ? new DateRange(today.withDayOfMonth(1), today)
                            : new DateRange(month.atDay(1), month.atEndOfMonth());
                }
                default -> current ? new DateRange(today.withDayOfYear(1), today)
                        : wholeYears(today.getYear() - 1, today.getYear() - 1);
            });
        }
        return Optional.empty();
    }

    private static Optional<DateRange> years(String text) {
        var years = YEAR_ONLY.matcher(text).results().map(m -> Integer.parseInt(m.group())).sorted().toList();
        return years.isEmpty() ? Optional.empty() : Optional.of(wholeYears(years.getFirst(), years.getLast()));
    }

    private static DateRange wholeYears(int first, int last) {
        return new DateRange(LocalDate.of(first, 1, 1), LocalDate.of(last, 12, 31));
    }

    // "3 feb to 9 june 2021": the first date takes its year from the second one.
    private static DateRange between(Part a, Part b, LocalDate today) {
        LocalDate from;
        LocalDate to;
        if (a.year() != null && b.year() == null) {
            from = a.first(a.year());
            to = b.last(a.year());
            if (to.isBefore(from)) to = b.last(a.year() + 1);
        } else {
            int year = b.year() != null ? b.year() : latestYear(b, today);
            to = b.last(year);
            from = a.first(a.year() != null ? a.year() : year);
            if (a.year() == null && from.isAfter(to)) from = a.first(year - 1);
        }
        return from.isAfter(to) ? new DateRange(to, from) : new DateRange(from, to);
    }

    // No year typed: the most recent one that is not in the future.
    private static int latestYear(Part part, LocalDate today) {
        return part.first(today.getYear()).isAfter(today) ? today.getYear() - 1 : today.getYear();
    }

    private static Part part(MatchResult m) {
        if (m.group("iso") != null) {
            return checked(number(m.group(4)), number(m.group(3)), number(m.group(2)));
        }
        if (m.group("dmy") != null) {
            int year = number(m.group(8));
            return checked(number(m.group(6)), number(m.group(7)), year < 100 ? 2000 + year : year);
        }
        if (m.group("dayMonth") != null) {
            return checked(number(m.group(10)), month(m.group(11)), number(m.group(12)));
        }
        if (m.group("monthDay") != null) {
            return checked(number(m.group(15)), month(m.group(14)), number(m.group(16)));
        }
        return checked(null, month(m.group(18)), number(m.group(19)));
    }

    private static Part checked(Integer day, int month, Integer year) {
        // 2024 is a leap year, so 29 Feb without a year is accepted here.
        LocalDate.of(year == null ? 2024 : year, month, day == null ? 1 : day);
        return new Part(day, month, year);
    }

    private static Integer number(String digits) {
        return digits == null ? null : Integer.valueOf(digits);
    }

    private static int month(String name) {
        return MONTHS.indexOf(name) + 1;
    }

    /**
     * Lower case, "9june" becomes "9 june", "3rd" becomes "3", and "febuary" becomes "february".
     */
    private static String tidy(String input) {
        var text = input.toLowerCase()
                .replaceAll("(\\d)\\s*(st|nd|rd|th)\\b", "$1")
                .replaceAll("(?<=\\d)(?=[a-z])|(?<=[a-z])(?=\\d)", " ")
                .replaceAll("[-–—]+(?=\\s*[a-z])|(?<=[a-z])\\s*[-–—]+", " ")
                .replaceAll("\\s+", " ");
        return Pattern.compile("[a-z]+").matcher(text).replaceAll(m -> tidyWord(m.group()));
    }

    private static String tidyWord(String word) {
        if (NUMBERS.contains(word)) {
            return String.valueOf(NUMBERS.indexOf(word));
        }
        for (var month : MONTHS) {
            boolean shortForm = word.length() >= 3 && month.startsWith(word);
            boolean typo = word.length() >= 5 && word.charAt(0) == month.charAt(0) && Typos.close(word, month);
            if (shortForm || typo || word.equals("sept") && month.equals("september")) return month;
        }
        return Typos.close(word, "month") ? "month" : word;
    }
}
