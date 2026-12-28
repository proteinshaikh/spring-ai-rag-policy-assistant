package com.zeeshan.policy;

import java.lang.Character.UnicodeScript;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/** A language as the model named it, such as "Arabic" and "ar". The browser sends it back. */
record Language(String name, String code) {

    static final Language ENGLISH = new Language("English", "en");

    private static final Set<String> OTHER_SCRIPTS = Set.of("ar", "hi", "ur", "bn", "ta", "te", "ml", "mr", "pa",
            "gu", "fa", "ne", "si", "ja", "zh", "ko", "ru", "uk", "el", "th", "am");

    /**
     * The model may answer "Devanagari" or "Roman Urdu". This turns it into a real language with its
     * code, and notes when the customer typed it in English letters.
     */
    static Language of(String name, String code, String text) {
        var plain = name == null ? "" : name.replace("Roman ", "").strip();
        var found = Arrays.stream(Locale.getISOLanguages()).map(Locale::of)
                .filter(l -> l.getDisplayLanguage(Locale.ENGLISH).equalsIgnoreCase(plain)
                        || plain.equalsIgnoreCase("Tagalog") && l.getLanguage().equals("fil")).findFirst()
                .orElseGet(() -> Locale.of(code == null ? "" : code.toLowerCase()));
        var english = found.getDisplayLanguage(Locale.ENGLISH);
        if (english.isEmpty() || english.equals(found.getLanguage())) return ENGLISH;
        boolean latinLetters = text.codePoints().filter(Character::isLetter)
                .allMatch(c -> UnicodeScript.of(c) == UnicodeScript.LATIN);
        boolean unusual = latinLetters && OTHER_SCRIPTS.contains(found.getLanguage());
        return new Language(english + (unusual ? " (in English letters)" : ""), found.getLanguage());
    }

    /** The name goes into a prompt, so accept only something that looks like a language name. */
    boolean isValid() {
        return name != null && name.matches("[\\p{L} ()-]{2,30}")
                && (code == null || code.matches("[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8}){0,2}"));
    }

    boolean isEnglish() {
        return name.equalsIgnoreCase("English");
    }

    /**
     * A quick guess without AI. True for another script, or when at least half of the words are not
     * in our English lists, such as "mera balance kitna hai". The model makes the final decision.
     */
    static boolean looksForeign(String text) {
        if (text.codePoints().filter(Character::isLetter)
                .anyMatch(c -> UnicodeScript.of(c) != UnicodeScript.LATIN)) {
            return true;
        }
        if (IntentMatcher.match(text).orElse(null) == Intent.HELP) return false;
        var words = Spelling.fix(text).toLowerCase().replaceAll("[^\\p{L}]+", " ").strip().split(" ");
        long unknown = 0;
        for (var word : words) {
            if (word.length() > 1 && !Spelling.known(word)) unknown++;
        }
        return unknown * 2 >= words.length && unknown > 0;
    }

    /** "٣" and "३" become "3", so that dates and amounts can be read. */
    static String plainDigits(String text) {
        var result = new StringBuilder();
        text.codePoints().forEach(c -> {
            if (Character.isDigit(c)) result.append(Character.digit(c, 10));
            else result.appendCodePoint(c);
        });
        return result.toString();
    }
}
