package io.github.damienllado.snapkeymapper;

import android.app.NotificationManager;
import android.content.Context;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;

/** Built-in actions ("snapkey:" links in the library): what people put on the side key that is not an app to open. */
final class Actions {
    static final String SCHEME = "snapkey:";
    private static volatile boolean torchOn;
    private static boolean watching;

    private Actions() {}

    /** An action that could not do its job: the reason to show, and the phone screen that fixes it (null if none). */
    static final class Failed extends IllegalStateException {
        final int reason;
        final String screen;

        Failed(int reason, String screen) {
            super("action failed");
            this.reason = reason;
            this.screen = screen;
        }
    }

    private static final java.util.List<String> NAMES = java.util.Arrays.asList("torch", "ringer", "play-pause", "next", "previous",
            "ring", "vibrate", "silent", "ring-vibrate", "unlocked-only");
    /** Put first in a series: the actions after it run only when the phone is unlocked with the screen on (see History.run). */
    static final String UNLOCKED_ONLY = SCHEME + "unlocked-only";
    private static final String TIMED = SCHEME + "silent?for=";

    /** Minutes of a "snapkey:silent?for=N" link: 0 when the link has no duration, -1 when N is not a number from 1 to 1440 (a day). */
    static int minutes(String link) {
        if (!link.startsWith(TIMED)) return 0;
        String n = link.substring(TIMED.length());
        if (!n.matches("[1-9][0-9]{0,3}")) return -1;
        int minutes = Integer.parseInt(n);
        return minutes <= 1440 ? minutes : -1;
    }

    /** True for a built-in action this version knows. */
    static boolean known(String link) { return link.startsWith(SCHEME) && (NAMES.contains(link.substring(SCHEME.length())) || minutes(link) > 0); }

    /** True when the screen is off or the lock screen is showing: a press in a pocket. */
    static boolean locked(Context c) {
        return c.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked() || !c.getSystemService(android.os.PowerManager.class).isInteractive();
    }

    static void run(Context c, String link) {
        int minutes = minutes(link);
        if (minutes > 0) {
            // silent now, and back to the mode of before when the time is up
            int before = c.getSystemService(AudioManager.class).getRingerMode();
            mode(c, AudioManager.RINGER_MODE_SILENT);
            Timed.start(c, minutes, before);
            return;
        }
        switch (link.substring(SCHEME.length())) {
            case "torch": torch(c); break;
            case "ringer": ringer(c); break;
            case "ring": fixed(c, AudioManager.RINGER_MODE_NORMAL); break;
            case "vibrate": fixed(c, AudioManager.RINGER_MODE_VIBRATE); break;
            case "silent": fixed(c, AudioManager.RINGER_MODE_SILENT); break;
            case "ring-vibrate":
                fixed(c, c.getSystemService(AudioManager.class).getRingerMode() == AudioManager.RINGER_MODE_NORMAL ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_NORMAL);
                break;
            case "unlocked-only": break; // on its own it does nothing
            case "play-pause": media(c, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); break;
            case "next": media(c, KeyEvent.KEYCODE_MEDIA_NEXT); break;
            case "previous": media(c, KeyEvent.KEYCODE_MEDIA_PREVIOUS); break;
            default: throw new IllegalArgumentException(c.getString(R.string.err_invalid_intent));
        }
    }

    /** Flashlight on, or off when it is on (also when turned on from the quick settings): no app opens. */
    private static void torch(Context c) {
        CameraManager cm = c.getSystemService(CameraManager.class);
        try {
            synchronized (Actions.class) {
                if (!watching) {
                    cm.registerTorchCallback(new CameraManager.TorchCallback() {
                        @Override
                        public void onTorchModeChanged(String id, boolean enabled) { torchOn = enabled; }
                    }, new Handler(Looper.getMainLooper()));
                    watching = true;
                }
            }
            for (String id : cm.getCameraIdList()) {
                if (Boolean.TRUE.equals(cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                    cm.setTorchMode(id, !torchOn);
                    return;
                }
            }
            throw new Failed(R.string.fail_no_flash, null);
        } catch (CameraAccessException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    /** Ring, then vibrate, then silent; silent only once Do Not Disturb access is given (Android requires it), else ring again. */
    private static void ringer(Context c) {
        AudioManager am = c.getSystemService(AudioManager.class);
        int mode = am.getRingerMode();
        boolean silentAllowed = c.getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted();
        int next = mode == AudioManager.RINGER_MODE_NORMAL ? AudioManager.RINGER_MODE_VIBRATE
                : mode == AudioManager.RINGER_MODE_VIBRATE && silentAllowed ? AudioManager.RINGER_MODE_SILENT
                : AudioManager.RINGER_MODE_NORMAL;
        mode(c, next);
        Timed.cancel(c);
        // vibrate goes back to ring when silent is not allowed: say why, once the mode is changed
        if (mode == AudioManager.RINGER_MODE_VIBRATE && !silentAllowed) throw new Failed(R.string.fail_dnd, android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
    }

    /** One ring mode whatever the current one; a return to sound that was waiting ("silent for a while") is dropped. */
    private static void fixed(Context c, int mode) {
        mode(c, mode);
        Timed.cancel(c);
    }

    /** Sets the ring mode. Android refuses to enter or leave silent without Do Not Disturb access: said with the screen that gives it. */
    static void mode(Context c, int mode) {
        try {
            c.getSystemService(AudioManager.class).setRingerMode(mode);
        } catch (SecurityException e) {
            throw new Failed(R.string.fail_dnd, android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
        }
    }

    /** The key a headset would send: the app playing music reacts to it. */
    private static void media(Context c, int code) {
        AudioManager am = c.getSystemService(AudioManager.class);
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }
}
