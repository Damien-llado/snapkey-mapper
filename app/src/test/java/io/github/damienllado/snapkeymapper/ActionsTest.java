package io.github.damienllado.snapkeymapper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ActionsTest {
    @Test
    public void minutesOfATimedLink() {
        assertEquals(0, Actions.minutes("snapkey:silent"));
        assertEquals(0, Actions.minutes("snapkey:torch"));
        assertEquals(1, Actions.minutes("snapkey:silent?for=1"));
        assertEquals(60, Actions.minutes("snapkey:silent?for=60"));
        assertEquals(1440, Actions.minutes("snapkey:silent?for=1440"));
        for (String bad : new String[]{"", "0", "007", "1441", "99999", "abc", "-5", "1.5", "60&x=1", "[MINUTES]"}) {
            assertEquals(bad, -1, Actions.minutes("snapkey:silent?for=" + bad));
        }
    }

    @Test
    public void onlyActionsOfThisVersionAreKnown() {
        for (String name : new String[]{"torch", "ringer", "play-pause", "next", "previous", "ring", "vibrate", "silent", "ring-vibrate", "unlocked-only", "silent?for=45"}) {
            assertTrue(name, Actions.known("snapkey:" + name));
        }
        for (String link : new String[]{"snapkey:", "snapkey:menu", "snapkey:silent?for=0", "snapkey:vibrate?for=10", "snapkey:ring?for=10", "snapkey:silent?x", "https://example.com", "snapkeymapper://add?v=1&r=actions-torch"}) {
            assertFalse(link, Actions.known(link));
        }
    }
}
