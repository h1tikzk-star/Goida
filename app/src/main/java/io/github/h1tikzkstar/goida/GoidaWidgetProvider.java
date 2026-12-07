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
    private static final String[][] DATA = {
        {"Русский 62","Литература 62","Алг/информ","Химия","Химия","География","",""},
        {"","Технология","Биология","Биология","География","Инфо/англ","Англ/англ","Англ/геом"},
        {"Русский 62","Физкультура","Физкультура","История 56","Алгеб/биолог","Алгебра/англ","МПС/алгебра","Алгебра (пр)"},
        {"","Геом/англ 50","Музыка","История 56","История 56","ОБЖ","",""},
        {"Русский 62","Литература 62","Физика","Физика","Стат/англ","Англ/стат","Геометрия (п)","Геометрия (п)"}
    };
    private static final int[] START = new int[8];
    private static final int[] END = new int[8];

    static {
        int[] starts = {8 * 60, 8 * 60 + 50, 9 * 60 + 40, 10 * 60 + 40,
                11 * 60 + 40, 12 * 60 + 30, 13 * 60 + 20, 14 * 60 + 10};
        int[] ends = {8 * 60 + 40, 9 * 60 + 30, 10 * 60 + 20, 11 * 60 + 20,
                12 * 60 + 20, 13 * 60 + 10, 14 * 60, 14 * 60 + 50};
        System.arraycopy(starts, 0, START, 0, 8);
        System.arraycopy(ends, 0, END, 0, 8);
    }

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
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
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

        Locale ru = new Locale("ru");
        String date = new SimpleDateFormat("EEEE, d MMMM", ru).format(now);
        date = date.substring(0, 1).toUpperCase(ru) + date.substring(1);
        v.setTextViewText(R.id.widgetDay, date);

        StringBuilder lessons = new StringBuilder();
        StringBuilder bells = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            String subject = DATA[day][i];
            boolean passed = !weekend && END[i] <= minute;
            if (passed || subject.isEmpty()) {
                lessons.append("\u00A0\n");
            } else {
                lessons.append(i + 1).append(". ").append(subjectIcon(subject)).append(" ").append(subject).append("\n");
            }
            bells.append(time(START[i])).append("–").append(time(END[i])).append("\n");
        }
        v.setTextViewText(R.id.lessonsText, lessons.toString());
        v.setTextViewText(R.id.bellsText, bells.toString());

        String focusSubject = "";
        for (int i = 0; i < 8; i++) {
            if (!DATA[day][i].isEmpty() && minute >= START[i] && minute < END[i]) {
                focusSubject = DATA[day][i];
                break;
            }
        }
        if (focusSubject.isEmpty()) {
            for (int i = 0; i < 8; i++) {
                if (!DATA[day][i].isEmpty() && START[i] > minute) {
                    focusSubject = DATA[day][i];
                    break;
                }
            }
        }
        v.setInt(R.id.widgetRoot, "setBackgroundColor", subjectBackground(focusSubject));

        Intent open = new Intent(context, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.widgetRoot, pi);
        manager.updateAppWidget(id, v);
    }

    private static String subjectIcon(String subject) {
        String s = subject.toLowerCase(new Locale("ru"));
        if (s.contains("физкульт")) return "🏃";
        if (s.contains("геом") || s.contains("алг") || s.contains("мат")) return "📐";
        if (s.contains("рус") || s.contains("лит")) return "📚";
        if (s.contains("ист")) return "🏛";
        if (s.contains("хим")) return "🧪";
        if (s.contains("физика")) return "⚛";
        if (s.contains("биол")) return "🌿";
        if (s.contains("географ")) return "🌍";
        if (s.contains("музык")) return "🎵";
        if (s.contains("обж")) return "🧭";
        if (s.contains("англ")) return "🔤";
        if (s.contains("инфо")) return "💻";
        if (s.contains("технолог")) return "🛠";
        if (s.contains("стат")) return "📊";
        return "📘";
    }

    private static int subjectBackground(String subject) {
        String s = subject.toLowerCase(new Locale("ru"));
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

        Calendar now = Calendar.getInstance();
        long nowMs = now.getTimeInMillis();
        Calendar next = (Calendar) now.clone();
        int dow = now.get(Calendar.DAY_OF_WEEK);
        boolean weekend = dow == Calendar.SATURDAY || dow == Calendar.SUNDAY;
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
        if (next.getTimeInMillis() <= nowMs) {
            next = (Calendar) now.clone();
            next.add(Calendar.DAY_OF_YEAR, 1);
            next.set(Calendar.HOUR_OF_DAY, 0);
            next.set(Calendar.MINUTE, 0);
            next.set(Calendar.SECOND, 5);
            next.set(Calendar.MILLISECOND, 0);
        }
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pi);
    }

    private static String time(int m) {
        return String.format(Locale.getDefault(), "%02d:%02d", m / 60, m % 60);
    }
}
