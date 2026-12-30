package com.zeeshan.policy;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Repairs typing mistakes before the message is understood: "credt crd" becomes "credit card" and
 * "tillw hen" becomes "till when". Only words that are in neither list are changed.
 */
final class Spelling {

    /**
     * Words a mistake can be repaired to.
     */
    private static final Set<String> BANK_WORDS = words("""
            account activity agent apply available avoid balance bill block borrow branch card cash certificate
            charge cheque close complaint contact cost credit customer date deadline debit details document
            download due early eligibility expense failed fee freeze funds gender history hours iban instalment
            installment interest international letter limit loan lost manager maximum minimum missing mobile money
            month monthly number outstanding owe password pay payday payment payslip policy purchase shopping shops spends stores swipe swiped today yesterday rate recognise
            refund relation relationship repay replacement rule salary savings send spend spending spent statement
            stolen swift transaction transfer until withdrawal
            january february march april june july august september october november december
            how much till what when where which want need show female male
            """);

    /**
     * Correct words that look like a bank word, such as "change" and "charge". Never repaired.
     */
    private static final Set<String> OTHER_WORDS = words("""
            a about above add address after again age ago all also always am an and any app are area ask at atm away
            back bad bank be because been before best better big book both boy bring broke brother but buy by call
            called came can car care cart cat change cheap check child city clear closed code cold come coming company
            could country daily data day days dead dear debt decision did died do does done down each else email
            emi emirates end ever every expired family far fast father feel few fifty file find fine fix food for form
            found free friend from full fund game get girl give go going gone good got great group had half happen
            happens happy has have he hello help her here hey hi high him his home hot house human i id if in income
            into is it its job joke just keep kind know lady land last late later least leave left less let life like
            line list little live load long look lose lot love low made mail main make man many may me mean meet men
            might miss mistake moment more morning most mother move my name near never new next nice no not note now of
            off offer office ok old on once one online only open opening or order other otp our out over own paid paper
            part party past people person phone pick pin place plan play please poem possible president price problem
            put question quick rain read ready real reason receive red refuse remit rent report resign resigned rest
            return rich right rm road room run safe said sale same sand save saw say see seen sell sent service shall
            she shop short should sign sister site small so some someone something son soon sorry sort start stay still
            stop store street such sure take taken talk tax team tell than thank thanks that the their them then there
            these they thing think this those time to today together told tomorrow too took town travel tree true try
            turn two type under up us use used very visa visit wage wages waiting walk wallet was water way we weather
            wedding week well went were who whole whose why wife will win with woman won word work world would write
            wrong year years yes yesterday yet you young your
            jan feb mar apr jun jul aug sep sept oct nov dec dispute recognize policies branches replace
            """);

    private static final Map<String, String> SHORT_FORMS = Map.ofEntries(
            Map.entry("bal", "balance"), Map.entry("stmt", "statement"), Map.entry("acc", "account"),
            Map.entry("acct", "account"), Map.entry("cc", "credit card"), Map.entry("txn", "transaction"),
            Map.entry("sal", "salary"), Map.entry("wen", "when"), Map.entry("wat", "what"),
            Map.entry("hw", "how"), Map.entry("u", "you"), Map.entry("ur", "your"), Map.entry("pls", "please"));

    private Spelling() {
    }

    static String fix(String text) {
        // Cut at the edges of words, so digits and punctuation stay as they are.
        var parts = new ArrayList<>(List.of(text.split("(?<=[A-Za-z])(?![A-Za-z])|(?<![A-Za-z])(?=[A-Za-z])")));
        for (int i = 0; i + 2 < parts.size(); i++) {
            if (parts.get(i + 1).equals(" ")) {
                var repaired = fixSpace(parts.get(i), parts.get(i + 2));
                if (repaired != null) {
                    parts.set(i, repaired);
                    parts.subList(i + 1, i + 3).clear();
                }
            }
        }
        parts.replaceAll(Spelling::fixWord);
        return String.join("", parts);
    }

    /**
     * "tillw hen", "store stoday" or "state ment". Returns null when there is nothing to repair.
     */
    private static String fixSpace(String first, String second) {
        if (!isWord(first) || !isWord(second) || known(first) && known(second)) return null;
        var joined = (first + second).toLowerCase();
        if (BANK_WORDS.contains(joined)) return joined;
        return split(joined);
    }

    private static String fixWord(String word) {
        if (!isWord(word)) return word;
        var typed = word.toLowerCase();
        if (SHORT_FORMS.containsKey(typed)) return SHORT_FORMS.get(typed);
        if (typed.length() < 3 || known(typed)) return word;
        var two = split(typed);
        if (two != null) return two;

        String best = word;
        int bestDistance = typed.length() >= 7 ? 3 : 2; // must be closer than this
        for (var candidate : BANK_WORDS) {
            int distance = Typos.distance(typed, candidate);
            // A three-letter word is only repaired when a letter is missing or two are swapped.
            boolean sure = typed.length() > 3 || candidate.length() == 4 || sameLetters(typed, candidate);
            if (sure && typed.charAt(0) == candidate.charAt(0) && distance < bestDistance) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }

    /**
     * "duedate" becomes "due date". Both parts need three letters, to avoid accidents.
     */
    private static String split(String joined) {
        for (int i = 3; i <= joined.length() - 3; i++) {
            var left = joined.substring(0, i);
            var right = joined.substring(i);
            if (BANK_WORDS.contains(left) && BANK_WORDS.contains(right)) return left + " " + right;
        }
        return null;
    }

    static boolean known(String word) {
        var typed = word.toLowerCase();
        return inLists(typed) || typed.endsWith("s") && inLists(typed.substring(0, typed.length() - 1));
    }

    private static boolean inLists(String word) {
        return BANK_WORDS.contains(word) || OTHER_WORDS.contains(word);
    }

    private static boolean sameLetters(String a, String b) {
        return a.chars().sorted().boxed().toList().equals(b.chars().sorted().boxed().toList());
    }

    private static boolean isWord(String part) {
        return !part.isEmpty() && part.chars().allMatch(c -> c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z');
    }

    // Keeps the order, so a tie always gives the same word.
    private static Set<String> words(String list) {
        return new LinkedHashSet<>(List.of(list.strip().split("\\s+")));
    }
}
