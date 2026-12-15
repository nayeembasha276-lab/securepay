package com.securepay.util;

public final class InputSanitizer {

    private InputSanitizer() {}

    public static String sanitize(String input) {
        if (input == null) {
            return null;
        }

        return input.trim()
                .replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", "");
    }
}