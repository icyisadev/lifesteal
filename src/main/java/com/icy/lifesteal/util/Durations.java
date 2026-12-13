package com.icy.lifesteal.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses "2h", "1w", "1d12h", "permanent" into milliseconds. -1 = permanent. */
public final class Durations {

    public static final long PERMANENT = -1L;

    private static final Pattern PART = Pattern.compile("(\\d+)\\s*([smhdw])", Pattern.CASE_INSENSITIVE);

    private Durations() {
    }

    public static long parse(String input, long fallback) {
        if (input == null || input.isBlank()) return fallback;
        String s = input.trim().toLowerCase();
        if (s.equals("permanent") || s.equals("perm") || s.equals("-1")) return PERMANENT;

        Matcher m = PART.matcher(s);
        long total = 0;
        boolean found = false;
        while (m.find()) {
            found = true;
            long n = Long.parseLong(m.group(1));
            total += switch (m.group(2).toLowerCase()) {
                case "s" -> n * 1_000L;
                case "m" -> n * 60_000L;
                case "h" -> n * 3_600_000L;
                case "d" -> n * 86_400_000L;
                case "w" -> n * 604_800_000L;
                default -> 0L;
            };
        }
        return found ? total : fallback;
    }

    public static String format(long millis) {
        if (millis == PERMANENT) return "permanent";
        long seconds = Math.max(1, millis / 1000);
        long w = seconds / 604_800; seconds %= 604_800;
        long d = seconds / 86_400; seconds %= 86_400;
        long h = seconds / 3_600; seconds %= 3_600;
        long m = seconds / 60; seconds %= 60;

        StringBuilder sb = new StringBuilder();
        if (w > 0) sb.append(w).append("w ");
        if (d > 0) sb.append(d).append("d ");
        if (h > 0) sb.append(h).append("h ");
        if (m > 0) sb.append(m).append("m ");
        if (seconds > 0 && w == 0 && d == 0) sb.append(seconds).append("s");
        return sb.toString().trim();
    }
}
