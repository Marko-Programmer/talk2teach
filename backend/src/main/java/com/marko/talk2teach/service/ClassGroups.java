package com.marko.talk2teach.service;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * BR-05: class group like {@code 7-А}: grade 1-12, hyphen, one capital Ukrainian letter.
 * Input such as {@code "7a"}, {@code " 7 - а "} or {@code "7-A"} (Latin A) becomes {@code "7-А"}.
 */
public final class ClassGroups {

    private static final Pattern FORMAT = Pattern.compile("^(1[0-2]|[1-9])-[А-ЯҐЄІЇ]$");

    /** Latin letters that look like Cyrillic ones (upper case). */
    private static final Map<Character, Character> LATIN_TO_CYRILLIC = Map.ofEntries(
            Map.entry('A', 'А'), Map.entry('B', 'В'), Map.entry('C', 'С'), Map.entry('E', 'Е'),
            Map.entry('H', 'Н'), Map.entry('I', 'І'), Map.entry('K', 'К'), Map.entry('M', 'М'),
            Map.entry('O', 'О'), Map.entry('P', 'Р'), Map.entry('T', 'Т'), Map.entry('X', 'Х'));

    private ClassGroups() {
    }

    /** Returns the class group in {@code 7-А} form, or {@code null} if it is not valid. */
    public static String normalize(String input) {
        if (input == null) {
            return null;
        }
        String value = input.replaceAll("\\s", "").toUpperCase(Locale.ROOT);

        StringBuilder result = new StringBuilder();
        for (char c : value.toCharArray()) {
            result.append(LATIN_TO_CYRILLIC.getOrDefault(c, c));
        }
        // "7А" -> "7-А"
        if (result.indexOf("-") < 0 && result.length() > 1) {
            result.insert(result.length() - 1, '-');
        }

        String normalized = result.toString();
        return FORMAT.matcher(normalized).matches() ? normalized : null;
    }
}
