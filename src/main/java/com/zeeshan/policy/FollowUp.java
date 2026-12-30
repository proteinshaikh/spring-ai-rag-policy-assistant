package com.zeeshan.policy;

import java.util.List;
import java.util.Set;

/**
 * Decides, without AI, whether a message only makes sense together with the questions before it.
 */
final class FollowUp {

    private static final int MAX_PREVIOUS = 3;

    // A message that names its topic can stand alone: "What is the loan fee?" but not "What is the fee?".
    private static final Set<String> TOPICS = Set.of("account", "accounts", "card", "cards", "credit", "loan", "loans",
            "salary", "transfer", "transfers", "statement", "statements", "cheque", "savings", "branch",
            "branches", "complaint", "password", "otp", "atm", "mobile", "emirates", "balance", "job", "pin");
    private static final Set<String> POINTERS = Set.of("she", "he", "her", "his", "him", "it", "its", "that",
            "they", "them", "those", "these", "one", "same", "another");

    private static final Set<String> PERSON = Set.of("she", "he", "her", "his", "him");

    private FollowUp() {
    }

    static boolean needsContext(String text) {
        var words = words(text);
        if (words.stream().anyMatch(TOPICS::contains)) return false;
        return words.size() <= 6 || words.stream().anyMatch(POINTERS::contains);
    }

    /**
     * "What is her email?" After a question about the manager, that is the person meant.
     */
    static boolean meansManager(String text, List<String> previous) {
        return needsContext(text) && words(text).stream().anyMatch(PERSON::contains)
                && previous.stream().anyMatch(q -> IntentMatcher.match(q).orElse(null) == Intent.MANAGER);
    }

    /**
     * Checks the model's rewrite. If "which documents" lost the word that made it a policy question,
     * a topic appeared that the customer never mentioned, or it still says "they" or "it", use the customer's own words instead.
     */
    static String checked(String rewritten, String text, List<String> previous) {
        boolean policy = IntentMatcher.match(text).orElse(null) == Intent.POLICY;
        boolean lostPolicy = policy && IntentMatcher.match(rewritten).orElse(null) != Intent.POLICY;
        var said = words(String.join(" ", previous) + " " + text);
        boolean newTopic = words(rewritten).stream().anyMatch(w -> TOPICS.contains(w) && !said.contains(w));
        boolean unclear = words(rewritten).stream().anyMatch(POINTERS::contains)
                && words(rewritten).stream().noneMatch(TOPICS::contains);
        if (policy && (lostPolicy || newTopic || unclear)) {
            // "what documents" + "loan" finds the right rule better than two whole sentences.
            var topics = words(previous.getLast()).stream().filter(TOPICS::contains).distinct().toList();
            if (!topics.isEmpty()) return text + " " + String.join(" ", topics);
        }
        return lostPolicy || newTopic || unclear
                ? previous.getLast() + ". " + text : rewritten;
    }

    private static List<String> words(String text) {
        return List.of(Spelling.fix(text).toLowerCase().replaceAll("[^a-z]+", " ").strip().split(" "));
    }

    /**
     * "what about last year?" keeps the topic of the last question that had one.
     */
    static Intent topicForPeriod(List<String> previous) {
        for (var question : previous.reversed()) {
            var intent = IntentMatcher.match(question);
            if (intent.isPresent()) {
                boolean spending = intent.get() == Intent.SPENDING || intent.get() == Intent.PURCHASES;
                return spending ? intent.get() : Intent.STATEMENT;
            }
        }
        return Intent.STATEMENT;
    }

    /**
     * The browser sends this list, so do not trust its size. Keeps the newest questions.
     */
    static List<String> recent(List<String> previous, int maxLength) {
        if (previous == null) return List.of();
        var usable = previous.stream()
                .filter(q -> q != null && !q.isBlank() && q.length() <= maxLength).map(String::strip).toList();
        return usable.subList(Math.max(0, usable.size() - MAX_PREVIOUS), usable.size());
    }
}
