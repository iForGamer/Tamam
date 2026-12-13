package com.tamam.app.comms;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

public class SmsSplitterTest {

    @Test
    public void shortMessageStaysWhole() {
        assertEquals(1, SmsSplitter.split("Update: Ahmed has now checked in.").size());
    }

    @Test
    public void arabicMessageIsSplitIntoShortPartsWithoutLosingWords() {
        String message = "طوارئ: أحمد ضغط زر الطوارئ الساعة 21:29.\n"
                + "الموقع: https://maps.google.com/?q=24.713598,46.675300\n"
                + "الرجاء الاتصال الآن.";

        List<String> parts = SmsSplitter.split(message);

        for (String part : parts) {
            assertTrue(part.length() <= SmsSplitter.UNICODE_LIMIT);
        }
        assertEquals(message.replaceAll("\\s+", " "), String.join(" ", parts)
                .replaceAll("\\s+", " "));
    }

    @Test
    public void longLatinMessageUsesTheLatinLimit() {
        StringBuilder message = new StringBuilder();
        for (int i = 0; i < 50; i++) {
            message.append("word ");
        }

        List<String> parts = SmsSplitter.split(message.toString());

        assertEquals(2, parts.size());
        assertTrue(parts.get(0).length() <= SmsSplitter.LATIN_LIMIT);
    }

    @Test
    public void textWithoutSpacesIsStillSplit() {
        StringBuilder message = new StringBuilder();
        for (int i = 0; i < 200; i++) {
            message.append('a');
        }

        assertEquals(2, SmsSplitter.split(message.toString()).size());
    }
}
