package com.grocery.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Utility class providing robust date/time formatting and parsing.
 */
public final class DateHelper {
    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private DateHelper() {}

    public static String formatDate(LocalDate date) {
        return date != null ? date.format(DATE_FMT) : "";
    }

    public static LocalDate parseDate(String text) {
        if (text == null || text.trim().isEmpty()) return LocalDate.now().plusDays(30);
        try {
            return LocalDate.parse(text.trim(), DATE_FMT);
        } catch (DateTimeParseException e) {
            return LocalDate.now().plusDays(30);
        }
    }

    public static String formatDateTime(LocalDateTime dt) {
        return dt != null ? dt.format(DATETIME_FMT) : "";
    }

    public static LocalDateTime parseDateTime(String text) {
        if (text == null || text.trim().isEmpty()) return LocalDateTime.now();
        try {
            return LocalDateTime.parse(text.trim(), DATETIME_FMT);
        } catch (DateTimeParseException e) {
            return LocalDateTime.now();
        }
    }

    public static String formatDisplay(LocalDateTime dt) {
        return dt != null ? dt.format(DISPLAY_FMT) : "";
    }
}
