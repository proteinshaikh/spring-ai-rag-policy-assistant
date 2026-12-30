package com.zeeshan.policy;

import java.util.List;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Checks a model's answer against the rules it was given. A small model sometimes changes a number,
 * such as 10,000 to 10,001. Then the customer gets the bank's own text instead.
 * This checks numbers only. It cannot tell whether the words around them are right.
 */
final class AnswerCheck {

    static final String UNKNOWN = "I don’t know that one. I can help with accounts, cards, loans, salary and "
            + "transfers, or you can ask your relationship manager.";

    private static final Pattern NUMBER = Pattern.compile("\\d+(?:,\\d{3})*(?:\\.\\d+)?");

    private AnswerCheck() {
    }

    /**
     * The rules are ordered best match first.
     */
    static String verified(String question, String answer, List<String> rules) {
        if (rules.isEmpty()) {
            return UNKNOWN;
        }
        var known = numbers(question + " " + String.join(" ", rules));
        boolean echo = answer.strip().equalsIgnoreCase(question.strip());
        if (!echo && known.containsAll(numbers(answer))) {
            return withoutTitle(answer);
        }
        return "Our policy says: " + withoutTitle(rules.getFirst());
    }

    /**
     * Removes the title that PolicyLoader puts in front of each rule, such as "Personal loan policy."
     */
    private static String withoutTitle(String text) {
        return text.replaceFirst("^[A-Z][a-z ]+ policy\\. ", "");
    }

    static boolean numbersComeFrom(String text, String source) {
        return numbers(source).containsAll(numbers(text));
    }

    private static Set<String> numbers(String text) {
        return NUMBER.matcher(text).results().map(MatchResult::group)
                .map(n -> n.replace(",", "")).collect(Collectors.toSet());
    }
}
