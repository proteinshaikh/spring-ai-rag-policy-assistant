package com.zeeshan.policy;

import java.util.Arrays;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/**
 * Asks the model to name the request when the rules cannot. The model sees only the typed text,
 * never account data, and can only pick a name from the list.
 */
@Component
class IntentClassifier {

    private static final Logger log = LoggerFactory.getLogger(IntentClassifier.class);

    private static final String SYSTEM = """
            You sort messages sent to a bank's chat. Pick the one name that fits best.
            A question about how, when, where or whether something can be done is POLICY.
            Anything unclear or not about banking is also POLICY.
            """ + Arrays.stream(Intent.values())
                    .map(i -> i + ": the customer wants to " + i.description)
                    .collect(Collectors.joining("\n"));

    record Choice(Intent intent) {}

    private final ChatClient chatClient;

    IntentClassifier(ChatClient.Builder builder) {
        this.chatClient = builder.defaultSystem(SYSTEM).build();
    }

    Intent classify(String text) {
        // The provider forces the reply into the shape of Choice, so it cannot be free text.
        var choice = chatClient.prompt().user(text).call()
                .entity(Choice.class, spec -> spec.useProviderStructuredOutput());
        var intent = choice == null || choice.intent() == null ? Intent.POLICY : choice.intent();
        log.debug("Model chose {}", intent);
        return intent;
    }
}
