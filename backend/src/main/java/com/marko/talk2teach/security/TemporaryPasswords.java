package com.marko.talk2teach.security;

import java.security.SecureRandom;

/**
 * BR-08: random 10-char temporary password for accounts created or reset by an admin.
 * Without look-alike characters (0/O, 1/l/I), because the admin passes it on by hand.
 * Always meets BR-03 (has a letter and a digit).
 */
public final class TemporaryPasswords {

    private static final int LENGTH = 10;
    private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private TemporaryPasswords() {
    }

    public static String generate() {
        String password;
        do {
            StringBuilder builder = new StringBuilder(LENGTH);
            for (int i = 0; i < LENGTH; i++) {
                builder.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
            }
            password = builder.toString();
        } while (!PasswordPolicy.isValid(password));
        return password;
    }
}
