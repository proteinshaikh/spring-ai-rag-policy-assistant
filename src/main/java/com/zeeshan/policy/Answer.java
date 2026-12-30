package com.zeeshan.policy;

import java.util.List;

/**
 * The reply to one message. The card may be null. Suggestions are follow-up buttons.
 */
record Answer(String answer, List<String> sources, Card card, List<String> suggestions) {

    static Answer of(String answer, Card card, String... suggestions) {
        return new Answer(answer, List.of(), card, List.of(suggestions));
    }
}
