package io.github.damienllado.snapkeymapper;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Build;

/** "Silent for a while": puts the ring mode of before back when the time is up. The time and the mode are kept in the settings, so a reboot or a stopped app only delays it. */
public class Timed extends BroadcastReceiver {
    private static final String AT = "revert.at", BACK = "revert.back", NOW = "now";
    static final int WAIT = 0, APPLY = 1, DROP = 2;

    /** What to do with a waiting return: put the mode back when its time has come (or on request), and drop it when the phone is no longer silent (the user chose another mode). */
    static int decide(long now, long at, boolean silent, boolean asked) {
        return !silent ? DROP : asked || now >= at ? APPLY : WAIT;
    }

    private static SharedPreferences p(Context c) { return c.getSharedPreferences("settings", Context.MODE_PRIVATE); }

    /** The mode to go back to: the one the phone had before the press; pressed again while still silent, the one kept by the first press; already silent with nothing waiting, ring. */
    static int back(int before, boolean waiting, int kept) {
        return before != AudioManager.RINGER_MODE_SILENT ? before : waiting ? kept : AudioManager.RINGER_MODE_NORMAL;
    }

    /** The phone was just put on silent for these minutes; before is the ring mode it had. Pressed again while waiting: the time starts again. */
    static synchronized void start(Context c, int minutes, int before) {
        int back = back(before, p(c).getLong(AT, 0) != 0, p(c).getInt(BACK, AudioManager.RINGER_MODE_NORMAL));
        p(c).edit().putLong(AT, System.currentTimeMillis() + minutes * 60_000L).putInt(BACK, back).apply();
        check(c, false);
    }

    /** Another ring mode was chosen with the key: nothing to put back any more. */
    static synchronized void cancel(Context c) {
        if (p(c).getLong(AT, 0) == 0) return;
        p(c).edit().remove(AT).remove(BACK).apply();
        c.getSystemService(AlarmManager.class).cancel(alarm(c, null));
        c.getSystemService(NotificationManager.class).cancel(4);
    }

    /** Called by the alarm, and as a safety net at boot, when listening starts and when the app opens: a return whose time has come is done, one still to come gets its alarm and its notification. */
    static synchronized void check(Context base, boolean asked) {
        long at = p(base).getLong(AT, 0);
        if (at == 0) return;
        Context c = Lang.wrap(base);
        try {
            apply(c, at, asked);
        } catch (RuntimeException e) {
            History.failed(c, new Prefs.Step(false, Actions.SCHEME + "silent?for=1"), e); // named "Silent for a while"; never silent about a failure, and the listener must survive
        }
    }

    private static void apply(Context c, long at, boolean asked) {
        int back = p(c).getInt(BACK, AudioManager.RINGER_MODE_NORMAL);
        boolean silent = c.getSystemService(AudioManager.class).getRingerMode() == AudioManager.RINGER_MODE_SILENT;
        int todo = decide(System.currentTimeMillis(), at, silent, asked);
        if (todo == WAIT) {
            AlarmManager am = c.getSystemService(AlarmManager.class);
            // exact when Android allows it without a new permission (the battery exemption of the setup); otherwise it may come late
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm(c, null));
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm(c, null));
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("listen", c.getString(R.string.channel_listen), NotificationManager.IMPORTANCE_LOW));
            nm.notify(4, new Notification.Builder(c, "listen")
                    .setSmallIcon(android.R.drawable.ic_lock_silent_mode)
                    .setContentTitle(c.getString(R.string.timed_title, android.text.format.DateFormat.getTimeFormat(c).format(new java.util.Date(at))))
                    .setContentText(c.getString(R.string.timed_text))
                    .setContentIntent(alarm(c, NOW))
                    .setAutoCancel(true)
                    .setGroup("timed") // on its own: bundled with the listening notification, a tap would open the app instead
                    .build());
            return;
        }
        cancel(c);
        if (todo == APPLY) Actions.mode(c, back);
    }

    private static PendingIntent alarm(Context c, String action) {
        return PendingIntent.getBroadcast(c, action == null ? 4 : 5, new Intent(c, Timed.class).setAction(action), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        check(c, NOW.equals(intent.getAction()));
    }
}
