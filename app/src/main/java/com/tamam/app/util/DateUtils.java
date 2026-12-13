package com.tamam.app.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

public final class DateUtils {

    public static final long MINUTE = 60_000L;
    public static final long DAY_MILLIS = 24 * 60 * MINUTE;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.US);
    private static final DateTimeFormatter TWELVE_HOUR =
            DateTimeFormatter.ofPattern("h:mm", Locale.US);
    private static final DateTimeFormatter FILE_STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmm", Locale.US);

    private DateUtils() {
    }

    public static String today() {
        return LocalDate.now().toString();
    }

    public static String dayOf(long millis) {
        return toLocal(millis).toLocalDate().toString();
    }

    public static String plusDays(String day, int amount) {
        return LocalDate.parse(day).plusDays(amount).toString();
    }

    public static long startOfDay(String day) {
        return LocalDate.parse(day).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static long endOfDay(String day) {
        return startOfDay(plusDays(day, 1)) - 1;
    }

    public static long millisAt(String day, String time) {
        return LocalDateTime.of(LocalDate.parse(day), LocalTime.parse(time, TIME))
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static String timeOf(long millis) {
        return toLocal(millis).format(TIME);
    }

    /**
     * Clock time for showing to people in 12-hour form, for example "9:00 AM".
     * The stored form ("HH:mm", see {@link #timeOf(long)}) never changes.
     */
    public static String displayTime(long millis) {
        return twelveHour(toLocal(millis).toLocalTime());
    }

    /** Same as {@link #displayTime(long)} for a stored "HH:mm" text. */
    public static String displayTime(String time) {
        if (!isValidTime(time)) {
            return time;
        }
        return twelveHour(LocalTime.parse(time, TIME));
    }

    private static String twelveHour(LocalTime time) {
        boolean arabic = "ar".equals(Locale.getDefault().getLanguage());
        String suffix = time.getHour() < 12 ? (arabic ? "ص" : "AM") : (arabic ? "م" : "PM");
        return time.format(TWELVE_HOUR) + " " + suffix;
    }

    public static String formatTime(int hour, int minute) {
        return LocalTime.of(hour, minute).format(TIME);
    }

    public static int hourOf(String time) {
        return LocalTime.parse(time, TIME).getHour();
    }

    public static int minuteOf(String time) {
        return LocalTime.parse(time, TIME).getMinute();
    }

    public static boolean isValidTime(String time) {
        if (time == null) {
            return false;
        }
        try {
            LocalTime.parse(time, TIME);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    public static boolean isValidDay(String day) {
        if (day == null) {
            return false;
        }
        try {
            LocalDate.parse(day);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    public static String displayDay(String day, Locale locale) {
        String pattern = "ar".equals(locale.getLanguage()) ? "EEE d MMM" : "EEE, d MMM";
        return LocalDate.parse(day).format(DateTimeFormatter.ofPattern(pattern, locale));
    }

    public static String displayDateTime(long millis, Locale locale) {
        return displayDay(dayOf(millis), locale) + " " + displayTime(millis);
    }

    public static String fileStamp(long millis) {
        return toLocal(millis).format(FILE_STAMP);
    }

    public static long toUtcDate(String day) {
        return LocalDate.parse(day).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    public static String fromUtcDate(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString();
    }

    private static LocalDateTime toLocal(long millis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault());
    }
}
