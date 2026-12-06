package com.marko.talk2teach.security;

import java.util.regex.Pattern;

/**
 * BR-03: a password has 8-64 chars, at least one letter and one digit.
 * Used by registration, password change and the bootstrap admin.
 */
public final class PasswordPolicy {

    private static final Pattern RULE = Pattern.compile("^(?=.*\\p{L})(?=.*\\d).{8,64}$");

    private PasswordPolicy() {
    }

    public static boolean isValid(String password) {
        return password != null && RULE.matcher(password).matches();
    }
}
