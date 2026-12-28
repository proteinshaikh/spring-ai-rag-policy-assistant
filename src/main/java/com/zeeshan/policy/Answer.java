package com.zeeshan.policy;

import java.util.List;

/**
 * The reply to one message. The card may be null. Suggestions are follow-up buttons, always in
 * English. The translation is null when the customer writes in English.
 */
record Answer(String answer, List<String> sources, Card card, List<String> suggestions, Translation translation) {

    /** understoodAs is the customer's message in English. The labels are the translated buttons. */
    record Translation(Language language, String understoodAs, List<String> suggestionLabels) {}

    Answer(String answer, List<String> sources, Card card, List<String> suggestions) {
        this(answer, sources, card, suggestions, null);
    }

    static Answer of(String answer, Card card, String... suggestions) {
        return new Answer(answer, List.of(), card, List.of(suggestions));
    }
}
