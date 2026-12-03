package io.github.h1tikzkstar.goida;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.util.Calendar;
import java.util.Locale;

public class GoidaWidgetProvider extends AppWidgetProvider {
    private static final String ACTION_UPDATE = "io.github.h1tikzkstar.goida.UPDATE";
    private static final String[][] DATA = {
        {"Русский 62","Литература 62","Алг/информ","Химия","Химия","География","",""},
        {"","Технология","Биология","Биология","География","Инфо/англ","Англ/англ","Англ/геом"},
        {"Русский 62","Физкультура","Физкультура","История 56","Алгеб/биолог","Алгебра/англ","МПС/алгебра","Алгебра (пр)"},
        {"Геометрия (6)","Геом/англ 50","Музыка","История 56","История 56","ОБЖ","",""},
        {"Русский 62","Литература 62","Физика","Физика","Стат/англ","Англ/стат","Геометрия (п)","Геометрия (п)"}
    };
    private static final String[] DAYS = {"Пн","Вт","Ср","Чт","Пт"};
    private static final int[] START = new int[8];
    private static final int[] END = new int[8];

    static {
        int t = 8 * 60;
        for (int i = 0; i < 8; i++) {
            START[i] = t;
            END[i] = t + 40;
            t += 40 + (i == 2 ? 20 : 10);
        }
    }

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) updateOne(context, manager, id);
        scheduleNext(context);
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ACTION_UPDATE.equals(action) || Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action) || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, GoidaWidgetProvider.class));
            for (int id : ids) updateOne(context, manager, id);
            scheduleNext(context);
        }
    }

    private void updateOne(Context context, AppWidgetManager manager, int id) {
        RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.widget_goida);
        Calendar now = Calendar.getInstance();
        int dow = now.get(Calendar.DAY_OF_WEEK);
        boolean weekend = dow == Calendar.SATURDAY || dow == Calendar.SUNDAY;
        int day = weekend ? 0 : dow - Calendar.MONDAY;
        int minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        int scheduleMinute = weekend ? -1 : minute;

        int active = -1;
        int next = -1;
        for (int i = 0; i < 8; i++) {
            if (!DATA[day][i].isEmpty() && scheduleMinute >= START[i] && scheduleMinute < END[i]) active = i;
            if (next < 0 && !DATA[day][i].isEmpty() && START[i] > scheduleMinute) next = i;
        }

        StringBuilder lessons = new StringBuilder();
        StringBuilder bells = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            boolean passed = !weekend && END[i] <= minute;
            String subject = DATA[day][i];
            if (passed || subject.isEmpty()) {
                lessons.append("\u00A0\n");
            } else {
                lessons.append(i == active ? "▶ " : "").append(i + 1).append(". ").append(subject).append("\n");
            }
            bells.append(i + 1).append(". ").append(time(START[i])).append("–").append(time(END[i])).append("\n");
        }

        v.setTextViewText(R.id.widgetDay, weekend ? "Пн" : DAYS[day]);
        v.setTextViewText(R.id.lessonsText, lessons.toString());
        v.setTextViewText(R.id.bellsText, bells.toString());

        int target = -1;
        String label;
        if (active >= 0) {
            target = END[active];
            label = "До конца урока " + (active + 1);
        } else if (next >= 0) {
            target = START[next];
            label = "До урока " + (next + 1);
        } else {
            label = "Уроки закончились";
        }

        String focusSubject = active >= 0 ? DATA[day][active] : (next >= 0 ? DATA[day][next] : "");
        v.setInt(R.id.widgetRoot, "setBackgroundColor", subjectBackground(focusSubject));
        v.setTextViewText(R.id.nextText, label);

        if (target >= 0) {
            Calendar targetTime = (Calendar) now.clone();
            if (weekend) {
                int daysUntilMonday = dow == Calendar.SATURDAY ? 2 : 1;
                targetTime.add(Calendar.DAY_OF_YEAR, daysUntilMonday);
            }
            targetTime.set(Calendar.HOUR_OF_DAY, target / 60);
            targetTime.set(Calendar.MINUTE, target % 60);
            targetTime.set(Calendar.SECOND, 0);
            targetTime.set(Calendar.MILLISECOND, 0);

            long remaining = Math.max(0, targetTime.getTimeInMillis() - now.getTimeInMillis());
            long totalMinutes = (remaining + 59999) / 60000;
            long hours = totalMinutes / 60;
            long minutes = totalMinutes % 60;
            String timer = hours > 0
                    ? String.format(Locale.getDefault(), "%d ч %02d м", hours, minutes)
                    : String.format(Locale.getDefault(), "%d мин", minutes);
            v.setTextViewText(R.id.countdown, timer);
        } else {
            v.setTextViewText(R.id.countdown, "—");
        }

        Intent open = new Intent(context, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.widgetRoot, pi);
        manager.updateAppWidget(id, v);
    }

    private static int subjectBackground(String subject) {
        String s = subject.toLowerCase(Locale.ROOT);
        if (s.contains("физкульт")) return 0xFF244A3B;
        if (s.contains("геом") || s.contains("алг") || s.contains("мат")) return 0xFF193B5A;
        if (s.contains("рус") || s.contains("лит") || s.contains("ист")) return 0xFF443047;
        if (s.contains("хим") || s.contains("физика")) return 0xFF17464B;
        if (s.contains("биол") || s.contains("географ")) return 0xFF294536;
        if (s.contains("музык") || s.contains("обж")) return 0xFF403252;
        if (s.contains("англ") || s.contains("инфо") || s.contains("технолог")) return 0xFF304052;
        if (s.contains("стат")) return 0xFF3D3A27;
        return 0xFF162433;
    }

    private void scheduleNext(Context context) {
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm == null) return;
        Intent intent = new Intent(context, GoidaWidgetProvider.class).setAction(ACTION_UPDATE);
        PendingIntent pi = PendingIntent.getBroadcast(context, 41, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Calendar when = Calendar.getInstance();
        when.add(Calendar.MINUTE, 1);
        when.set(Calendar.SECOND, 0);
        when.set(Calendar.MILLISECOND, 0);
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when.getTimeInMillis(), pi);
    }

    private static String time(int m) {
        return String.format(Locale.getDefault(), "%02d:%02d", m / 60, m % 60);
    }
}
