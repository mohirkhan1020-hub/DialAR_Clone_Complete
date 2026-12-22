package com.dialar.clone.util;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class PhoneNumberUtils {
    private static final Set<String> EMERGENCY_NUMBERS = new HashSet<>(
            Arrays.asList("999", "112", "911", "100", "101", "102", "199")
    );

    private PhoneNumberUtils() {}

    public static String cleanNumber(String raw) {
        if (raw == null) return "";
        return raw.replaceAll("[^0-9+*#]", "");
    }

    public static boolean isEmergencyNumber(String raw) {
        String cleaned = cleanNumber(raw);
        return EMERGENCY_NUMBERS.contains(cleaned);
    }

    public static String formatBangladeshNumber(String raw) {
        String cleaned = cleanNumber(raw);
        if (cleaned.isEmpty() || isEmergencyNumber(cleaned)) {
            return cleaned;
        }
        if (cleaned.startsWith("+880")) {
            return cleaned;
        }
        if (cleaned.startsWith("880") && cleaned.length() >= 12) {
            return "+" + cleaned;
        }
        if (cleaned.startsWith("01") && cleaned.length() == 11) {
            return "+88" + cleaned;
        }
        if (cleaned.startsWith("1") && cleaned.length() == 10) {
            return "+880" + cleaned;
        }
        return cleaned;
    }

    public static String formatDuration(long seconds) {
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        if (h > 0) {
            return String.format("%02d:%02d:%02d", h, m, s);
        }
        return String.format("%02d:%02d", m, s);
    }
}
