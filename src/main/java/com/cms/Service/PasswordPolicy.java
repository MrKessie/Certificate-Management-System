package com.cms.Service;

/** The rules every new password must meet. */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;

    private PasswordPolicy() {
    }

    /** @return why the password is not acceptable, or null if it is */
    public static String problem(String password) {
        if (password == null || password.length() < MIN_LENGTH) {
            return "The password must be at least " + MIN_LENGTH + " characters long.";
        }
        if (password.length() > 72) {
            return "The password must be at most 72 characters long.";
        }
        if (!password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            return "The password must contain at least one letter and one number.";
        }
        return null;
    }
}
