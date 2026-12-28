package com.zeeshan.policy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Translates a message to English, so the rest of the app needs only one language, and translates
 * the reply back. Numbers are hidden from the model: it sees "You have [N1] AED", never the balance.
 */
@Component
class Translator {

    private static final Logger log = LoggerFactory.getLogger(Translator.class);

    private static final String TO_ENGLISH = """
            You get a message that a customer typed to a bank's chat.
            Name its language in English, give the two-letter language code, and translate the message to English.
            If it is another language written in English letters, name it like "Roman Urdu".
            Keep every number and date. Never answer the message.

            Examples:
            كم رصيدي -> language: Arabic, code: ar, english: what is my balance
            mera balance kitna hai -> language: Roman Urdu, code: ur, english: what is my balance
            necesito un extracto de marzo de 2024 -> language: Spanish, code: es, english: i need a statement for march 2024
            my fridge exploded -> language: English, code: en, english: my fridge exploded
            """;

    private static final String FROM_ENGLISH = """
            You translate the replies of a bank's chat from English into %s.
            Use simple, polite, everyday words.
            Each line is one text. Return one translation for each line, in the same order.
            Copy marks such as [N1] and the word AED exactly. Never add or explain anything.
            """;

    private static final Pattern NUMBER = Pattern.compile("\\d(?:[\\d,.]*\\d)?");
    private static final Pattern MARK = Pattern.compile("\\[N(\\d+)]");
    private static final int CACHE_SIZE = 300;

    record Incoming(Language language, String english) {}
    record Detected(String language, String code, String english) {}
    record Texts(List<String> texts) {}
    private record Key(String language, List<String> texts) {}

    private final ChatClient chatClient;
    private final boolean translateReplies;

    // The texts have no numbers in them, so one translation fits every balance.
    private final Map<Key, List<String>> cache = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, List<String>> eldest) {
            return size() > CACHE_SIZE;
        }
    });

    Translator(ChatClient.Builder builder, @Value("${app.translate-replies}") boolean translateReplies) {
        this.chatClient = builder.build();
        this.translateReplies = translateReplies;
    }

    Incoming toEnglish(String text) {
        var result = chatClient.prompt().system(TO_ENGLISH)
                .user(u -> u.text("{text}").param("text", Language.plainDigits(text)))
                .call().entity(Detected.class, spec -> spec.useProviderStructuredOutput());
        boolean usable = result != null && result.english() != null && !result.english().isBlank()
                && result.english().length() <= 500;
        return usable ? new Incoming(Language.of(result.language(), result.code(), text), result.english())
                : new Incoming(Language.ENGLISH, text);
    }

    /** Returns the English answer when the translation fails or loses a number. */
    Answer translate(Answer answer, Language language, String understoodAs) {
        var english = new ArrayList<String>();
        english.add(answer.answer());
        english.addAll(answer.suggestions());
        List<String> texts = english;
        try {
            if (translateReplies) texts = translate(english, language);
        } catch (RuntimeException e) {
            log.warn("Could not translate the reply, sending English", e);
        }
        // The browser uses this language for the voice and for the buttons.
        var used = texts == english ? Language.ENGLISH : language;
        return new Answer(texts.getFirst(), answer.sources(), answer.card(), answer.suggestions(),
                new Answer.Translation(used, understoodAs, texts.subList(1, texts.size())));
    }

    private List<String> translate(List<String> english, Language language) {
        var numbers = new ArrayList<String>();
        var masked = english.stream().map(text -> mask(text, numbers)).toList();
        var key = new Key(language.name(), masked);
        var translated = cache.get(key);
        if (translated == null) {
            translated = askModel(masked, language);
            if (!sameMarks(masked, translated)) {
                log.warn("The translation to {} changed the numbers, sending English", language.name());
                return english;
            }
            cache.put(key, translated);
        }
        return translated.stream()
                .map(text -> MARK.matcher(text).replaceAll(m -> numbers.get(Integer.parseInt(m.group(1)) - 1)))
                .toList();
    }

    private List<String> askModel(List<String> masked, Language language) {
        var lines = masked.stream().map(text -> text.replaceAll("\\s+", " ")).collect(Collectors.joining("\n"));
        var result = chatClient.prompt().system(FROM_ENGLISH.formatted(language.name()))
                .user(u -> u.text("{lines}").param("lines", lines))
                .call().entity(Texts.class, spec -> spec.useProviderStructuredOutput());
        return result == null || result.texts() == null ? List.of() : result.texts();
    }

    static String mask(String text, List<String> numbers) {
        return NUMBER.matcher(text).replaceAll(m -> {
            numbers.add(m.group());
            return "[N" + numbers.size() + "]";
        });
    }

    /** Every text must keep its own marks, and no other digits may appear. */
    static boolean sameMarks(List<String> masked, List<String> translated) {
        if (masked.size() != translated.size()) return false;
        for (int i = 0; i < masked.size(); i++) {
            var text = translated.get(i);
            if (text == null || text.isBlank() || text.equals(masked.get(i)) || !marks(masked.get(i)).equals(marks(text))
                    || MARK.matcher(text).replaceAll("").codePoints().anyMatch(Character::isDigit)) {
                return false;
            }
        }
        return true;
    }

    private static List<String> marks(String text) {
        return MARK.matcher(text).results().map(m -> m.group()).sorted().toList();
    }
}
