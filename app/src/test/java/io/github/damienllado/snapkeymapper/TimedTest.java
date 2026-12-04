package io.github.damienllado.snapkeymapper;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TimedTest {
    @Test
    public void theReturnWaitsForItsTime() {
        assertEquals(Timed.WAIT, Timed.decide(1_000, 2_000, true, false));
        assertEquals(Timed.APPLY, Timed.decide(2_000, 2_000, true, false));
        assertEquals(Timed.APPLY, Timed.decide(9_000, 2_000, true, false)); // late: after a reboot, or an alarm Android delayed
    }

    @Test
    public void theModeToGoBackToIsTheOneBeforeThePress() {
        int ring = 2, vibrate = 1, silent = 0; // AudioManager.RINGER_MODE_*
        assertEquals(vibrate, Timed.back(vibrate, false, ring));
        assertEquals(ring, Timed.back(silent, false, vibrate));   // already silent, nothing waiting: ring
        assertEquals(vibrate, Timed.back(silent, true, vibrate)); // pressed again while still silent: the first press decides
        assertEquals(ring, Timed.back(ring, true, vibrate));      // sound put back by hand, then pressed again: the mode of now
    }

    @Test
    public void aTapOnTheNotificationDoesItNow() {
        assertEquals(Timed.APPLY, Timed.decide(1_000, 2_000, true, true));
    }

    @Test
    public void aModeChosenByHandIsNeverOverwritten() {
        assertEquals(Timed.DROP, Timed.decide(1_000, 2_000, false, false));
        assertEquals(Timed.DROP, Timed.decide(9_000, 2_000, false, false));
        assertEquals(Timed.DROP, Timed.decide(1_000, 2_000, false, true));
    }
}
