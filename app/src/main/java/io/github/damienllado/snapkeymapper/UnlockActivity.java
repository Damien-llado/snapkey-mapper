package io.github.damienllado.snapkeymapper;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

/**
 * An app chosen for a press, pressed with the phone locked: without this it opens behind the lock screen, with the
 * screen still dark. This invisible screen turns the screen on, asks Android to unlock (fingerprint, face or PIN), and
 * opens the app once unlocked; nothing opens if the unlock is cancelled. Not exported: only this app starts it.
 */
public class UnlockActivity extends Activity {
    private static final String TARGET = "target";

    /** Opens the app after the unlock; the target intent never leaves this app. */
    static void open(Context c, Intent target) {
        c.startActivity(new Intent(c, UnlockActivity.class).putExtra(TARGET, target)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        // invisible to the end: no dark status bar or navigation bar drawn while the lock screen asks to unlock
        getWindow().setDecorFitsSystemWindows(false);
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        getWindow().setNavigationBarColor(android.graphics.Color.TRANSPARENT);
        android.view.WindowManager.LayoutParams lp = getWindow().getAttributes(); // and no black band around the camera
        lp.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        getWindow().setAttributes(lp);
        @SuppressWarnings("deprecation") // the typed getParcelableExtra is Android 13+, the app starts at Android 11
        Intent target = getIntent().getParcelableExtra(TARGET);
        if (target == null) {
            finish();
            return;
        }
        KeyguardManager km = getSystemService(KeyguardManager.class);
        if (!km.isKeyguardLocked()) { // screen was only off, no lock to pass
            open(target);
            return;
        }
        started = android.os.SystemClock.uptimeMillis();
        ask(km, target);
    }

    private long started;
    private boolean asked;

    /** Asks Android to unlock; the app opens once unlocked, nothing opens if the unlock is cancelled. */
    private void ask(KeyguardManager km, Intent target) {
        km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
            @Override
            public void onDismissSucceeded() { open(target); }

            @Override
            public void onDismissCancelled() { again(km, target); }

            @Override
            public void onDismissError() { again(km, target); }
        });
    }

    /**
     * The screen turning on can cancel the first request: ColorOS 17 resets the lock screen once the screen is on,
     * about 0.2 s after the request (Find X9 Pro, 2026-12-17). Asked once more right away in that case; a cancel by the user
     * comes later and closes this screen.
     */
    private void again(KeyguardManager km, Intent target) {
        if (!asked && km.isKeyguardLocked() && android.os.SystemClock.uptimeMillis() - started < 1500) {
            asked = true;
            getWindow().getDecorView().post(() -> ask(km, target));
        } else {
            finish();
        }
    }

    private void open(Intent target) {
        try {
            startActivity(target);
        } catch (RuntimeException e) {
            android.widget.Toast.makeText(this, getString(R.string.fail_app_missing), android.widget.Toast.LENGTH_LONG).show();
        }
        finish();
        overridePendingTransition(0, 0);
    }
}
