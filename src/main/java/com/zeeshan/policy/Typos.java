package com.zeeshan.policy;

/**
 * Forgives small spelling mistakes: "creadit" is close to "credit", "statments" to "statement".
 */
final class Typos {

    private Typos() {
    }

    static boolean close(String typed, String word) {
        return within(typed, word) || typed.length() > 4 && typed.endsWith("s")
                && within(typed.substring(0, typed.length() - 1), word);
    }

    private static boolean within(String typed, String word) {
        if (typed.isEmpty()) return false;
        // Short words must match exactly, or "will" would look like "bill".
        int shorter = Math.min(typed.length(), word.length());
        int allowed = shorter >= 7 ? 2 : shorter >= 5 ? 1 : 0;
        // People rarely get the first letter wrong, and "opening" is not "spending".
        return typed.equals(word)
                || typed.charAt(0) == word.charAt(0) && Math.abs(typed.length() - word.length()) <= allowed && distance(typed, word) <= allowed;
    }

    /**
     * Number of letters to add, remove, replace or swap to turn a into b.
     */
    static int distance(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) d[i][0] = i;
        for (int j = 0; j <= b.length(); j++) d[0][j] = j;
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int change = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(Math.min(d[i - 1][j], d[i][j - 1]) + 1, d[i - 1][j - 1] + change);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + 1);
                }
            }
        }
        return d[a.length()][b.length()];
    }
}
