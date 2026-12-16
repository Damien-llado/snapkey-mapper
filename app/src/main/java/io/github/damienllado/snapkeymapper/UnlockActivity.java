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
        km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
            @Override
            public void onDismissSucceeded() { open(target); }

            @Override
            public void onDismissCancelled() { finish(); }

            @Override
            public void onDismissError() { finish(); }
        });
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
