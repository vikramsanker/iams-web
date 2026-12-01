package com.iams.security;

import java.security.SecureRandom;

public final class PasswordPolicy {
    public static final int MIN_LENGTH = 10;
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#%*-_";
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordPolicy() {}

    /** Returns an error message, or null when the password is acceptable. */
    public static String check(String username, String password) {
        if (password == null || password.length() < MIN_LENGTH) {
            return "Password must be at least " + MIN_LENGTH + " characters.";
        }
        if (password.length() > 128) {
            return "Password must be at most 128 characters.";
        }
        if (username != null && password.toLowerCase().contains(username.toLowerCase())) {
            return "Password must not contain the username.";
        }
        return null;
    }

    public static String generate() {
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
