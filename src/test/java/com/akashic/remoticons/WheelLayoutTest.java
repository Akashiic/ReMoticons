package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.akashic.remoticons.emote.EmoteRegistry;
import com.akashic.remoticons.wheel.WheelLayout;

class WheelLayoutTest {

    /** A filled wheel, as a player might arrange it. */
    private static final String[] SAMPLE = { "dance", "clap", "no", "cheer", "lie", "sit", "yes", "wave" };

    @Test
    void aNewWheelIsEmpty() {
        WheelLayout l = WheelLayout.defaults();
        for (int i = 0; i < WheelLayout.SLOTS; i++) assertNull(l.get(i), "slot " + i);
        assertArrayEquals(WheelLayout.DEFAULT, l.toConfig());
    }

    @Test
    void anEmoteIsOnTheWheelOnce() {
        WheelLayout l = new WheelLayout(SAMPLE);
        l.set(0, "clap"); // clap was in slot 1: the two swap
        assertEquals("clap", l.get(0));
        assertEquals("dance", l.get(1));
        l.set(2, "laugh");
        assertEquals("laugh", l.get(2));
        assertEquals(-1, l.indexOf("no"));
    }

    @Test
    void configRoundTripDropsUnknownIds() {
        WheelLayout l = new WheelLayout(SAMPLE);
        l.clear(3);
        String[] cfg = l.toConfig();
        assertEquals("", cfg[3]);
        assertEquals(l, WheelLayout.fromConfig(cfg, Arrays.asList(EmoteRegistry.BUILT_IN)));
        WheelLayout r = WheelLayout.fromConfig(new String[] { "gone", "dance" }, Arrays.asList(EmoteRegistry.BUILT_IN));
        assertNull(r.get(0));
        assertEquals("dance", r.get(1));
        assertArrayEquals(new String[] { "", "dance", "", "", "", "", "", "" }, r.toConfig());
    }
}
