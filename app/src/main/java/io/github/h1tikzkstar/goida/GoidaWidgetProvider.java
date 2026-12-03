package io.github.h1tikzkstar.goida;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.os.Build;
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
        for (int i=0;i<8;i++) { START[i]=t; END[i]=t+40; t += 40 + (i==2 ? 20 : 10); }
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
        int day = dow == Calendar.SUNDAY ? 0 : dow - Calendar.MONDAY;
        if (day < 0 || day > 4) day = 0;
        int minute = now.get(Calendar.HOUR_OF_DAY)*60 + now.get(Calendar.MINUTE);
        int active = -1, next = -1;
        for (int i=0;i<8;i++) {
            if (!DATA[day][i].isEmpty() && minute >= START[i] && minute < END[i]) active=i;
            if (next < 0 && !DATA[day][i].isEmpty() && START[i] > minute) next=i;
        }
        StringBuilder lessons = new StringBuilder();
        StringBuilder bells = new StringBuilder();
        for (int i=0;i<8;i++) {
            String name = DATA[day][i].isEmpty() ? "—" : DATA[day][i];
            String marker = i==active ? "▶ " : "";
            lessons.append(marker).append(i+1).append(". ").append(name).append("\n");
            bells.append(i+1).append(". ").append(time(START[i])).append("–").append(time(END[i])).append("\n");
        }
        v.setTextViewText(R.id.widgetDay, DAYS[day]);
        v.setTextViewText(R.id.lessonsText, lessons.toString().trim());
        v.setTextViewText(R.id.bellsText, bells.toString().trim());

        int target = -1;
        String label;
        if (active >= 0) { target=END[active]; label="До конца урока "+(active+1); }
        else if (next >= 0) { target=START[next]; label="До урока "+(next+1); }
        else { label="Уроки закончились"; }
        v.setTextViewText(R.id.nextText, label);
        if (target >= 0) {
            Calendar targetTime = (Calendar) now.clone();
            targetTime.set(Calendar.HOUR_OF_DAY, target/60);
            targetTime.set(Calendar.MINUTE, target%60);
            targetTime.set(Calendar.SECOND, 0);
            targetTime.set(Calendar.MILLISECOND, 0);
            long remaining = Math.max(0, targetTime.getTimeInMillis()-now.getTimeInMillis());
            if (Build.VERSION.SDK_INT >= 24) v.setChronometerCountDown(R.id.countdown, true);
            v.setChronometer(R.id.countdown, SystemClock.elapsedRealtime()+remaining, "%s", true);
        } else {
            if (Build.VERSION.SDK_INT >= 24) v.setChronometerCountDown(R.id.countdown, false);
            v.setChronometer(R.id.countdown, SystemClock.elapsedRealtime(), "%s", false);
            v.setTextViewText(R.id.countdown, "—");
        }
        Intent open = new Intent(context, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.widgetRoot, pi);
        manager.updateAppWidget(id, v);
    }

    private void scheduleNext(Context context) {
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm == null) return;
        Intent intent = new Intent(context, GoidaWidgetProvider.class).setAction(ACTION_UPDATE);
        PendingIntent pi = PendingIntent.getBroadcast(context, 41, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Calendar now = Calendar.getInstance();
        int minute = now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE);
        int nextMinute = 24*60;
        for (int s : START) if (s > minute) nextMinute = Math.min(nextMinute, s);
        for (int e : END) if (e > minute) nextMinute = Math.min(nextMinute, e);
        Calendar when=(Calendar)now.clone();
        if (nextMinute < 24*60) { when.set(Calendar.HOUR_OF_DAY,nextMinute/60); when.set(Calendar.MINUTE,nextMinute%60); }
        else { when.add(Calendar.DAY_OF_YEAR,1); when.set(Calendar.HOUR_OF_DAY,8); when.set(Calendar.MINUTE,0); }
        when.set(Calendar.SECOND,2); when.set(Calendar.MILLISECOND,0);
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when.getTimeInMillis(), pi);
    }
    private static String time(int m) { return String.format(Locale.getDefault(), "%02d:%02d", m/60, m%60); }
}
