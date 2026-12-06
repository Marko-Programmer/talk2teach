package com.marko.talk2teach.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * BR-02: Ukrainian phone number stored as {@code +380XXXXXXXXX}.
 * Accepts {@code 0671234567}, {@code 380671234567}, {@code +38 (067) 123-45-67} and similar.
 */
public final class Phones {

    /** Optional prefix "+380", "380" or "0", then the 9-digit subscriber number. */
    private static final Pattern FORMAT = Pattern.compile("^(?:\\+?380|0)(\\d{9})$");

    private Phones() {
    }

    /** Returns the phone in {@code +380XXXXXXXXX} form, or {@code null} if it is not valid. */
    public static String normalize(String input) {
        if (input == null) {
            return null;
        }
        String value = input.replaceAll("[\\s()\\-]", "");
        Matcher matcher = FORMAT.matcher(value);
        return matcher.matches() ? "+380" + matcher.group(1) : null;
    }
}
