package com.zeeshan.policy;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/**
 * Turns "is she male or female" into "Is my relationship manager male or female?", so the rest of
 * the app only sees full questions. The model gets the customer's earlier questions, never our
 * answers, because answers contain account data.
 */
@Component
class FollowUpRewriter {

    private static final Logger log = LoggerFactory.getLogger(FollowUpRewriter.class);

    private static final String SYSTEM = """
            You get a bank customer's earlier questions and their new message.
            Rewrite the new message as one full question that makes sense alone.
            Replace words like she, it or that with what they refer to. Use the latest earlier question that fits.
            If the new message is about something else, return it unchanged.
            Never answer it. Never add facts, names or numbers.
            
            Examples:
            Earlier: who is my relationship manager | New: what is her email | Result: what is my relationship manager's email
            Earlier: can I repay my loan early | New: what is the fee | Result: what is the fee to repay my loan early
            Earlier: i want a credit card | New: which documents | Result: which documents do I need for a credit card
            Earlier: show my balance | New: who won the football | Result: who won the football
            """;

    record FullQuestion(String question) {
    }

    private final ChatClient chatClient;

    FollowUpRewriter(ChatClient.Builder builder) {
        this.chatClient = builder.defaultSystem(SYSTEM).build();
    }

    String rewrite(List<String> previous, String text) {
        var earlier = String.join(" | ", previous);
        var result = chatClient.prompt()
                // A parameter, so that braces typed by the customer are not read as a template.
                .user(u -> u.text("Earlier: {earlier}\nNew: {text}").param("earlier", earlier).param("text", text))
                .call()
                .entity(FullQuestion.class, spec -> spec.useProviderStructuredOutput());
        var question = result == null || result.question() == null ? "" : result.question().strip();
        boolean usable = !question.isEmpty() && question.length() <= 300
                && AnswerCheck.numbersComeFrom(question, earlier + " " + text);
        log.debug("Follow-up rewritten: {}", usable);
        return usable ? question : text;
    }
}
