package cc.holey.linenotificationenhancer;

import android.content.Context;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Formats message timestamps using the chosen style; the 12/24-hour clock follows the system setting. */
final class TimestampFormatter {
    static final String KEY = "date_time_format";
    private TimestampFormatter() { }

    static String style(Context context) {
        return TimestampStyles.validOrDefault(AppState.prefs(context).getString(KEY, TimestampStyles.DEFAULT));
    }

    static String format(Context context, long stamp) { return format(context, style(context), stamp, ScreenshotDemo.now()); }

    static String format(Context context, String style, long stamp, long now) {
        Locale locale = context.getResources().getConfiguration().getLocales().get(0);
        String clock = android.text.format.DateFormat.is24HourFormat(context) ? "Hm" : "hm";
        Date date = new Date(stamp);
        switch (style) {
            case TimestampStyles.TIME: return pattern(locale, clock).format(date);
            case TimestampStyles.DATE_TIME: return pattern(locale, "yMd" + clock).format(date);
            case TimestampStyles.ISO: return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(date);
            default:
                Calendar message = Calendar.getInstance(); message.setTimeInMillis(stamp);
                Calendar today = Calendar.getInstance(); today.setTimeInMillis(now);
                if (sameDay(message, today)) return pattern(locale, clock).format(date);
                Calendar yesterday = (Calendar) today.clone(); yesterday.add(Calendar.DAY_OF_YEAR, -1);
                if (sameDay(message, yesterday))
                    return context.getString(R.string.yesterday_time, pattern(locale, clock).format(date));
                boolean sameYear = message.get(Calendar.YEAR) == today.get(Calendar.YEAR);
                return pattern(locale, (sameYear ? "MMMd" : "yMMMd") + clock).format(date);
        }
    }

    private static SimpleDateFormat pattern(Locale locale, String skeleton) {
        return new SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale, skeleton), locale);
    }

    private static boolean sameDay(Calendar first, Calendar second) {
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR)
            && first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR);
    }
}
