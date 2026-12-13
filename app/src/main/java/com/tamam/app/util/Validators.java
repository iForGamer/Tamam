package com.tamam.app.util;

import java.time.LocalTime;
import java.util.regex.Pattern;

public final class Validators {

    public static final int PIN_LENGTH = 4;

    private static final Pattern PHONE = Pattern.compile("\\+?[0-9]{7,15}");
    private static final Pattern PIN = Pattern.compile("[0-9]{" + PIN_LENGTH + "}");
    private static final String PHONE_SEPARATORS = " -().";
    private static final int LAST_MINUTE_OF_DAY = 23 * 60 + 59;

    private Validators() {
    }

    public static boolean isValidName(String name) {
        return name != null && !name.trim().isEmpty();
    }

    public static String normalizePhone(String phone) {
        StringBuilder result = new StringBuilder();
        if (phone == null) {
            return "";
        }
        for (char character : phone.trim().toCharArray()) {
            if (Character.isDigit(character)) {
                result.append(Character.digit(character, 10));
            } else if (PHONE_SEPARATORS.indexOf(character) < 0) {
                result.append(character);
            }
        }
        return result.toString();
    }

    public static boolean isValidPhone(String phone) {
        return PHONE.matcher(normalizePhone(phone)).matches();
    }

    public static boolean isValidPin(String pin) {
        return pin != null && PIN.matcher(pin).matches();
    }

    public static boolean isDeadlineWithinDay(String checkinTime, int deadlineMinutes) {
        if (!DateUtils.isValidTime(checkinTime) || deadlineMinutes <= 0) {
            return false;
        }
        int start = LocalTime.parse(checkinTime).toSecondOfDay() / 60;
        return start + deadlineMinutes <= LAST_MINUTE_OF_DAY;
    }

    public static boolean isValidDateRange(String startDay, String endDay) {
        if (!DateUtils.isValidDay(startDay)) {
            return false;
        }
        return endDay == null
                || DateUtils.isValidDay(endDay) && endDay.compareTo(startDay) >= 0;
    }
}
