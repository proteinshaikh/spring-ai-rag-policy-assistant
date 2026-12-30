package com.zeeshan.policy;

import static com.zeeshan.policy.Intent.*;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Recognises common requests with plain rules, so they are instant, free and always the same.
 * Returns empty when unsure. Then IntentClassifier asks the AI model.
 */
final class IntentMatcher {

    private static final Set<String> SMALL_TALK = Set.of("hi", "hello", "hey", "hiya", "salam", "good",
            "morning", "afternoon", "evening", "thanks", "thank", "you", "ok", "okay", "help", "menu", "there", "me");

    // These words ask about a rule, not about the customer's own money.
    private static final Set<String> RULE_WORDS = Set.of("limit", "limits", "fee", "fees", "charge", "charges",
            "cost", "costs", "policy", "policies", "rule", "rules", "minimum", "maximum", "interest", "rate",
            "rates", "refund", "refunded", "failed", "password", "otp", "document", "documents", "certificate",
            "letter", "replacement", "eligibility", "close", "early", "international", "dispute",
            "job", "resign", "resigned", "recognise", "recognize",
            "twice", "duplicate", "complaint", "branch", "branches", "hours");

    private final List<String> words;

    private IntentMatcher(String text) {
        words = List.of(Spelling.fix(text).toLowerCase().replaceAll("[^a-z]+", " ").strip().split(" "));
    }

    static Optional<Intent> match(String text) {
        return Optional.ofNullable(new IntentMatcher(text).find());
    }

    private Intent find() {
        boolean rule = words.stream().anyMatch(RULE_WORDS::contains);
        boolean card = has("card", "cards");
        boolean creditCard = has("credit") && card || has("creditcard");
        boolean wants = has("want", "need", "new", "apply", "get", "give", "open");

        if (SMALL_TALK.containsAll(words)) return HELP;
        if (!rule && card && has("lost", "stolen", "stole", "block", "freeze", "missing")) return BLOCK_CARD;
        if (asksAboutShops(rule)) return PURCHASES;
        if ((creditCard && !wants && has("my", "bill", "due", "outstanding", "owe", "pay", "payment"))
                || has("card") && has("bill", "outstanding")) return CARD_DETAILS;
        if (asksWhenToPay()) return CARD_DETAILS;
        if (has("loan", "loans", "borrow") && has("can") && has("get", "borrow", "take")) return LOAN;
        if (rule) return POLICY;

        if (has("statement")) return STATEMENT;
        if (has("manager", "relationship", "human", "agent", "contact", "rm")) return MANAGER;
        if (has("salary", "payslip", "wages", "payday")) return SALARY;
        if (has("loan", "loans", "borrow", "emi", "instalment", "installment")) return LOAN;
        if (creditCard || card && wants && !has("debit")) return CREDIT_CARD;
        // "Where did my money go?" asks about spending, not about the balance.
        if (has("spend", "spent", "spending", "expense") || has("money") && has("go", "went", "gone")) return SPENDING;
        if (has("transaction", "purchase", "activity")) return TRANSACTIONS;
        if (has("iban", "swift") || has("account") && has("number", "details")) return ACCOUNT_DETAILS;
        if (has("transfer", "send", "remit") && !has("how", "when", "why", "what")) return TRANSFER;
        if (has("balance", "savings", "funds") || has("money") && has("my", "have", "left")) return BALANCE;
        // "Is she male or female?" The manager is the only person this chat talks about.
        if (asksGender()) return MANAGER;
        return null;
    }

    // "Till when can I pay to avoid interest?" The credit card is the only bill this customer has.
    private boolean asksWhenToPay() {
        if (has("loan", "borrow", "salary", "transfer", "refund", "statement", "failed")) return false;
        boolean pay = has("pay", "payment", "repay");
        return has("due", "deadline")
                || pay && has("when", "till", "until", "avoid", "minimum")
                || pay && has("last") && has("date", "day")
                || has("interest") && has("avoid")
                || has("credit") && has("available", "left");
    }

    /**
     * "I went to these stores today, how much did I spend and in how many shops?"
     */
    private boolean asksAboutShops(boolean rule) {
        boolean spent = has("spend", "spent", "swipe", "swiped");
        boolean shops = has("shop", "shops", "store", "stores", "shopping", "mall");
        return spent && (shops || has("today", "yesterday", "card", "swipe", "swiped"))
                || !rule && shops && has("how") && has("much", "many");
    }

    static boolean asksGender(String text) {
        return new IntentMatcher(text).asksGender();
    }

    private boolean asksGender() {
        return has("gender", "male", "female", "woman", "lady");
    }

    private boolean has(String... wanted) {
        for (var word : words) {
            for (var target : wanted) {
                if (Typos.close(word, target)) return true;
            }
        }
        return false;
    }
}
