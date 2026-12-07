package io.github.h1tikzkstar.goida;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class GoidaWidgetProvider extends AppWidgetProvider {
    private static final String ACTION_UPDATE = "io.github.h1tikzkstar.goida.UPDATE";

    // 8Б: Monday through Friday; empty cells stay empty.
    private static final String[][] LESSONS = {
        {"", "Русский язык", "Литература", "Алг./информ.", "Химия", "Химия", "География", ""},
        {"", "Технология", "Биология", "Биология", "География", "Инфо/англ.", "Англ./англ.", "Англ./геом."},
        {"Русский язык", "Физкультура", "Физкультура", "История", "Алгебра/биология", "Алгебра/англ.", "МПС/алгебра", "Алгебра (пр.)"},
        {"Геометрия (6)", "Геом./англ.", "Музыка", "История", "История", "ОБЖ", "", ""},
        {"Русский язык", "Литература", "Физика", "Физика", "Стат./англ.", "Англ./стат.", "Геометрия (п)", "Геометрия (п)"}
    };

    private static final int[] START = {
        8 * 60, 8 * 60 + 50, 9 * 60 + 40, 10 * 60 + 40,
        11 * 60 + 40, 12 * 60 + 30, 13 * 60 + 20, 14 * 60 + 10
    };
    private static final int[] END = {
        8 * 60 + 40, 9 * 60 + 30, 10 * 60 + 20, 11 * 60 + 20,
        12 * 60 + 20, 13 * 60 + 10, 14 * 60, 14 * 60 + 50
    };

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) updateOne(context, manager, id);
        scheduleNext(context);
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ACTION_UPDATE.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)
                || "android.intent.action.TIME_SET".equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, GoidaWidgetProvider.class));
            for (int id : ids) updateOne(context, manager, id);
            scheduleNext(context);
        }
    }

    private void updateOne(Context context, AppWidgetManager manager, int id) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_goida);
        Calendar now = Calendar.getInstance();
        int weekday = now.get(Calendar.DAY_OF_WEEK);
        int dayIndex = (weekday == Calendar.SATURDAY || weekday == Calendar.SUNDAY)
                ? 0 : weekday - Calendar.MONDAY;

        Locale ru = new Locale("ru");
        String date = new SimpleDateFormat("EEEE, d MMMM", ru).format(now);
        date = date.substring(0, 1).toUpperCase(ru) + date.substring(1);
        views.setTextViewText(R.id.widgetDate, date);

        StringBuilder lessonRows = new StringBuilder();
        StringBuilder bellRows = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            String subject = LESSONS[dayIndex][i];
            if (subject.isEmpty()) {
                lessonRows.append("\u00A0\n");
            } else {
                lessonRows.append(time(START[i])).append("  ").append(subject).append("\n");
            }
            bellRows.append(time(START[i])).append("–").append(time(END[i])).append("\n");
        }
        views.setTextViewText(R.id.lessonsText, lessonRows.toString());
        views.setTextViewText(R.id.bellsText, bellRows.toString());

        Intent open = new Intent(context, MainActivity.class);
        PendingIntent pending = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widgetRoot, pending);
        manager.updateAppWidget(id, views);
    }

    private void scheduleNext(Context context) {
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm == null) return;
        Intent intent = new Intent(context, GoidaWidgetProvider.class).setAction(ACTION_UPDATE);
        PendingIntent pending = PendingIntent.getBroadcast(context, 41, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Calendar now = Calendar.getInstance();
        long nowMs = now.getTimeInMillis();
        Calendar next = null;
        int weekday = now.get(Calendar.DAY_OF_WEEK);
        boolean weekend = weekday == Calendar.SATURDAY || weekday == Calendar.SUNDAY;
        if (!weekend) {
            for (int end : END) {
                Calendar candidate = (Calendar) now.clone();
                candidate.set(Calendar.HOUR_OF_DAY, end / 60);
                candidate.set(Calendar.MINUTE, end % 60);
                candidate.set(Calendar.SECOND, 5);
                candidate.set(Calendar.MILLISECOND, 0);
                if (candidate.getTimeInMillis() > nowMs) {
                    next = candidate;
                    break;
                }
            }
        }
        if (next == null) {
            next = (Calendar) now.clone();
            next.add(Calendar.DAY_OF_YEAR, 1);
            next.set(Calendar.HOUR_OF_DAY, 0);
            next.set(Calendar.MINUTE, 0);
            next.set(Calendar.SECOND, 5);
            next.set(Calendar.MILLISECOND, 0);
        }
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pending);
    }

    private static String time(int minutes) {
        return String.format(Locale.getDefault(), "%02d:%02d", minutes / 60, minutes % 60);
    }
}
