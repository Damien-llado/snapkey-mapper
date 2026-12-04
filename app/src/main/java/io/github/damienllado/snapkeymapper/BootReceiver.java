package io.github.damienllado.snapkeymapper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** After boot: reading the log requires the app in the foreground, so we only offer a restart notification. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        // after a reboot or an update of the app the listener is gone, and Android only gives the log access back with a screen on display
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action) && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) return;
        Timed.check(c, false); // a reboot drops the alarm of "silent for a while"
        if (Prefs.active(c)) ListenService.warnStopped(c);
    }
}
