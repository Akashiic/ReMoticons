package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.akashic.remoticons.emote.EmoteRegistry;
import com.akashic.remoticons.wheel.WheelLayout;

class WheelLayoutTest {

    @Test
    void defaultsMatchTheDesign() {
        WheelLayout l = WheelLayout.defaults();
        assertEquals("dance", l.get(0));
        assertEquals("wave", l.get(7));
        for (String id : WheelLayout.DEFAULT) assertTrue(
            Arrays.asList(EmoteRegistry.BUILT_IN)
                .contains(id),
            id);
    }

    @Test
    void anEmoteIsOnTheWheelOnce() {
        WheelLayout l = WheelLayout.defaults();
        l.set(0, "clap"); // clap was in slot 1: the two swap
        assertEquals("clap", l.get(0));
        assertEquals("dance", l.get(1));
        l.set(2, "laugh");
        assertEquals("laugh", l.get(2));
        assertEquals(-1, l.indexOf("no"));
    }

    @Test
    void configRoundTripDropsUnknownIds() {
        WheelLayout l = WheelLayout.defaults();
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
