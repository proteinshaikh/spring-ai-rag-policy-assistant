package com.zeeshan.policy;

/**
 * What the customer wants. POLICY means: answer from the policy documents with RAG.
 */
enum Intent {
    BALANCE("see how much money they have, or whether they are short of money"),
    STATEMENT("get or download an account statement"),
    TRANSACTIONS("see recent transactions or payments"),
    SPENDING("see what they spent, by category"),
    PURCHASES("know how much they spent in shops, or in how many shops, for example today"),
    SALARY("check whether or when their salary arrived"),
    CREDIT_CARD("get a new credit card"),
    CARD_DETAILS("see their own credit card bill, limit or due date"),
    LOAN("borrow money, pay for something big, or work out an instalment"),
    MANAGER("speak to a person, or contact their relationship manager"),
    BLOCK_CARD("report a lost or stolen card, or freeze it"),
    ACCOUNT_DETAILS("see their IBAN or account number"),
    TRANSFER("send money to someone now"),
    HELP("say hello, say thanks, or ask what this chat can do"),
    POLICY("anything else, such as rules, fees, limits, documents or how something works");

    final String description;

    Intent(String description) {
        this.description = description;
    }
}
