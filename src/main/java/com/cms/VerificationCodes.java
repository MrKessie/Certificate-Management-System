package com.cms;

import java.security.SecureRandom;
import java.util.Locale;

/**
 * Public verification codes such as "7KQ2-M9XD": 8 characters from an alphabet without look-alike
 * characters (no 0/O, 1/I/L), so they are easy to read off paper. That is 40 random bits, far too many
 * to guess, and the public lookup is rate-limited as well.
 */
public final class VerificationCodes {

    private static final char[] ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int LENGTH = 8;

    private VerificationCodes() {
    }

    public static String generate() {
        StringBuilder code = new StringBuilder(LENGTH + 1);
        for (int i = 0; i < LENGTH; i++) {
            if (i == LENGTH / 2) {
                code.append('-');
            }
            code.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return code.toString();
    }

    /**
     * Turns what a person typed ("7kq2 m9xd", "7KQ2M9XD") into the stored form ("7KQ2-M9XD").
     *
     * @return the normalised code, or null if it cannot be a valid code
     */
    public static String normalise(String input) {
        if (input == null) {
            return null;
        }
        String compact = input.toUpperCase(Locale.ROOT).replaceAll("[^0-9A-Z]", "");
        if (compact.length() != LENGTH) {
            return null;
        }
        for (char c : compact.toCharArray()) {
            if (new String(ALPHABET).indexOf(c) < 0) {
                return null;
            }
        }
        return compact.substring(0, LENGTH / 2) + "-" + compact.substring(LENGTH / 2);
    }
}
