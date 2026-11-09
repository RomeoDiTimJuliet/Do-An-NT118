package com.doan.studyy.core.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Doc moc thoi gian ISO-8601 ma Study Service tra ve.
 *
 * <p>Vi sao khong dung {@code java.time.Instant.parse}: {@code java.time} chi
 * co san tu Android 8 (API 26) va can desugaring de chay tren {@code minSdk}
 * 24. Mot ham parse nho o day re hon nhieu so voi them mot compiler plugin
 * vao ca build.
 *
 * <p>Dinh dang backend tra ve:
 * <pre>
 * 2026-11-09T07:14:41.910061175Z     // Instant.toString() cua Java
 * 2026-11-09T07:14:41Z
 * 2026-11-09T14:14:41+07:00
 * </pre>
 * Phan le giay co the co 0-9 chu so. Gia tri tra ve la epoch milliseconds.
 */
public final class IsoTime {

    /** {@code YYYY-MM-DDTHH:MM:SS[.fraction][Z|+HH:MM|-HH:MM]} */
    private static final Pattern PATTERN = Pattern.compile(
            "^(\\d{4})-(\\d{2})-(\\d{2})[T ](\\d{2}):(\\d{2}):(\\d{2})"
                    + "(?:\\.(\\d{1,9}))?"
                    + "(Z|[+-]\\d{2}:?\\d{2})?$"
    );

    private IsoTime() {
        throw new AssertionError("No instance for IsoTime");
    }

    /**
     * Doi chuoi ISO-8601 sang epoch milliseconds.
     *
     * @return epoch millis, hoac {@code null} neu chuoi rong / sai dinh dang
     */
    @Nullable
    public static Long parseMillis(@Nullable String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if (value.isEmpty()) {
            return null;
        }

        Matcher matcher = PATTERN.matcher(value);
        if (!matcher.matches()) {
            return null;
        }

        int year = parseInt(matcher.group(1));
        int month = parseInt(matcher.group(2));
        int day = parseInt(matcher.group(3));
        int hour = parseInt(matcher.group(4));
        int minute = parseInt(matcher.group(5));
        int second = parseInt(matcher.group(6));

        int millis = 0;
        String fraction = matcher.group(7);
        if (fraction != null) {
            // Chi lay 3 chu so dau: du chinh xac cho dong ho hien thi.
            String padded = (fraction + "000").substring(0, 3);
            millis = parseInt(padded);
        }

        TimeZone zone = TimeZone.getTimeZone("UTC");
        String offset = matcher.group(8);
        if (offset != null && !offset.isEmpty() && !"Z".equals(offset)) {
            String sign = offset.substring(0, 1);
            String digits = offset.substring(1).replace(":", "");
            int hours = parseInt(digits.substring(0, 2));
            int minutes = parseInt(digits.substring(2, 4));
            int totalMinutes = hours * 60 + minutes;
            if ("-".equals(sign)) {
                totalMinutes = -totalMinutes;
            }
            zone = TimeZone.getTimeZone(
                    String.format(Locale.ROOT, "GMT%+03d:%02d",
                            totalMinutes / 60,
                            Math.abs(totalMinutes % 60))
            );
        }

        Calendar calendar = new GregorianCalendar(zone, Locale.ROOT);
        calendar.clear();
        calendar.set(year, month - 1, day, hour, minute, second);
        calendar.set(Calendar.MILLISECOND, millis);
        return calendar.getTimeInMillis();
    }

    private static int parseInt(@NonNull String value) {
        return Integer.parseInt(value);
    }
}
