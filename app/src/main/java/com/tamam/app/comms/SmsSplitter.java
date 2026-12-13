package com.tamam.app.comms;

import java.util.ArrayList;

public final class SmsSplitter {

    static final int LATIN_LIMIT = 150;
    static final int UNICODE_LIMIT = 67;

    private static final int LAST_LATIN_CHARACTER = 127;

    private SmsSplitter() {
    }

    public static ArrayList<String> split(String message) {
        int limit = isLatin(message) ? LATIN_LIMIT : UNICODE_LIMIT;
        ArrayList<String> parts = new ArrayList<>();
        String rest = message.trim();
        while (rest.length() > limit) {
            int cut = lastBreak(rest, limit);
            parts.add(rest.substring(0, cut).trim());
            rest = rest.substring(cut).trim();
        }
        parts.add(rest);
        return parts;
    }

    private static boolean isLatin(String message) {
        for (int i = 0; i < message.length(); i++) {
            if (message.charAt(i) > LAST_LATIN_CHARACTER) {
                return false;
            }
        }
        return true;
    }

    private static int lastBreak(String text, int limit) {
        for (int i = limit; i > 0; i--) {
            if (Character.isWhitespace(text.charAt(i))) {
                return i;
            }
        }
        return limit;
    }
}
