package inari;

import android.text.TextUtils;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** The day that matters to the two: kept as 20250214, told as the time since then. */
final class Since {
    private Since() {}

    static int of(int year, int month, int day) {
        return year * 10000 + month * 100 + day;
    }

    static Calendar day(int since) {
        Calendar day = Calendar.getInstance();
        day.clear();
        day.set(since / 10000, since / 100 % 100 - 1, since % 100);
        return day;
    }

    static String date(int since) {
        return DateFormat.getDateInstance(DateFormat.LONG).format(day(since).getTime());
    }

    /** Years, months and days from one day to another, as people count them. */
    static int[] between(int since, int until) {
        int months = (until / 10000 - since / 10000) * 12 + until / 100 % 100 - since / 100 % 100;
        if (later(since, months).after(day(until))) {
            months--;
        }
        if (months < 0) {
            return new int[3];
        }
        long days = Math.round((day(until).getTimeInMillis() - later(since, months).getTimeInMillis()) / 86_400_000.0);  // rounded: summer time
        return new int[] {months / 12, months % 12, (int) days};
    }

    /** The same day some months later, or the last one of a shorter month. */
    private static Calendar later(int since, int months) {
        Calendar day = day(since);
        day.add(Calendar.MONTH, months);
        return day;
    }

    private static int today() {
        Calendar now = Calendar.getInstance();
        return of(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH));
    }

    /** Whether some months or years are complete today. */
    static boolean today(int since) {
        int[] parts = since == 0 ? new int[3] : between(since, today());
        return parts[2] == 0 && parts[0] + parts[1] > 0;
    }

    static String text(int since, boolean love) {
        return since == 0 ? "" : text(between(since, today()), love);
    }

    static String text(int[] parts, boolean love) {
        String[][] names = {{"ano", "anos", "year", "years"}, {"mês", "meses", "month", "months"}, {"dia", "dias", "day", "days"}};
        List<String> said = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            if (parts[i] > 0) {
                said.add(parts[i] + " " + (parts[i] == 1 ? Look.say(names[i][0], names[i][2]) : Look.say(names[i][1], names[i][3])));
            }
        }
        if (said.isEmpty()) {
            return Look.say("Começa hoje", "It starts today");
        }
        String last = said.remove(said.size() - 1);
        String time = said.isEmpty() ? last : TextUtils.join(", ", said) + Look.say(" e ", " and ") + last;
        if (parts[2] == 0) {
            return Look.say("Hoje faz " + time, time + " today");
        }
        return love ? Look.say("Juntos há " + time, "Together for " + time) : Look.say("Há " + time, "For " + time);
    }
}
