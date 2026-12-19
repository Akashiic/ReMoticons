package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.akashic.remoticons.engine.AnimationFile;
import com.akashic.remoticons.engine.EmoteDef;
import com.akashic.remoticons.engine.Sessions;

class SessionsTest {

    static final class Body implements Sessions.Actor {

        final int id;
        double x, y = 64, z;
        float yaw;
        boolean free = true;
        int dim;

        Body(int id, double x, double z) {
            this.id = id;
            this.x = x;
            this.z = z;
        }

        @Override
        public int entity() {
            return id;
        }

        @Override
        public int dimension() {
            return dim;
        }

        @Override
        public double x() {
            return x;
        }

        @Override
        public double y() {
            return y;
        }

        @Override
        public double z() {
            return z;
        }

        @Override
        public float yaw() {
            return yaw;
        }

        @Override
        public boolean free() {
            return free;
        }
    }

    final Map<Integer, Body> bodies = new HashMap<>();
    final List<String> notices = new ArrayList<>();
    boolean room = true;
    final Sessions.World world = new Sessions.World() {

        @Override
        public Sessions.Actor actor(int entity) {
            return bodies.get(entity);
        }

        @Override
        public boolean fits(int dimension, double x, double y, double z) {
            return room;
        }
    };
    final Sessions.Effects fx = new Sessions.Effects() {

        @Override
        public void place(Sessions.Actor actor, double x, double y, double z, float yaw) {
            Body b = (Body) actor;
            b.x = x;
            b.y = y;
            b.z = z;
            b.yaw = yaw;
        }

        @Override
        public void notice(int entity, String key, String arg) {
            notices.add(entity + ":" + key);
        }
    };

    Sessions s;
    EmoteDef wave, carry, dance;
    Body a, b, c;

    @BeforeEach
    void setUp() throws Exception {
        s = new Sessions(new Sessions.Rules());
        List<EmoteDef> defs = EmoteDef.fromFile(AnimationFile.parse(EngineTest.WAVE), new ArrayList<>());
        wave = defs.get(0);
        defs = EmoteDef.fromFile(AnimationFile.parse(EngineTest.CARRY), new ArrayList<>());
        carry = defs.get(0);
        dance = defs.get(1);
        a = new Body(1, 0.5, 0.5);
        b = new Body(2, 2.5, 0.5);
        c = new Body(3, 40, 40);
        for (Body x : new Body[] { a, b, c }) bodies.put(x.id, x);
    }

    @Test
    void aSoloEmoteEndsWhenItIsOverOrThePlayerWalks() {
        s.use(a, wave, 100, fx);
        assertNotNull(s.of(1));
        assertFalse(
            s.of(1)
                .waiting());
        s.tick(110, world, fx);
        assertNotNull(s.of(1));
        s.tick(123, world, fx); // one second and a little more
        assertNull(s.of(1), "a one-off ends at its end");

        s.use(a, dance, 200, fx);
        s.tick(1000, world, fx);
        assertNotNull(s.of(1), "holding the last frame lasts");
        a.x += 1;
        s.tick(1001, world, fx);
        assertNull(s.of(1), "walking away ends it");
        assertTrue(notices.isEmpty(), notices.toString());
    }

    @Test
    void usingAgainTooSoonIsIgnored() {
        s.use(a, wave, 100, fx);
        long v = s.of(1)
            .version();
        s.use(a, dance, 103, fx);
        assertEquals(
            v,
            s.of(1)
                .version());
        s.use(a, dance, 120, fx);
        assertSame(dance, s.of(1).emote);
        a.free = false;
        s.use(a, wave, 200, fx);
        assertTrue(notices.contains("1:busy"));
    }

    @Test
    void anInteractionWaitsThenPlaysForBoth() {
        a.yaw = 0;
        s.use(a, carry, 0, fx);
        Sessions.Session w = s.of(1);
        assertTrue(w.waiting());
        assertTrue(notices.contains("1:waiting"));
        s.tick(5, world, fx);
        s.join(c, 1, world, 10, fx);
        assertTrue(notices.contains("3:too_far"));
        room = false;
        s.join(b, 1, world, 10, fx);
        assertTrue(notices.contains("2:no_room"));
        room = true;
        s.join(b, 1, world, 12, fx);
        assertFalse(w.waiting(), "both roles taken: it starts");
        assertEquals(12, w.since());
        assertSame(w, s.of(2));
        assertEquals("carried", w.roleOf(2));
        // the carried one's root is 12 px in front (Bedrock -z): with yaw 0, +z in the world; he faces yaw + 90
        assertEquals(0.5, b.x, 1e-9);
        assertEquals(0.5 + 12 / 16.0, b.z, 1e-9);
        assertEquals(64, b.y, 1e-9, "on the ground; the lift is drawn");
        assertEquals(90f, b.yaw);
        // a third cannot join a full one, and both are held in place
        c.x = 1;
        c.z = 1;
        s.join(c, 1, world, 13, fx);
        assertTrue(notices.contains("3:gone"));
        b.x += 3;
        s.tick(14, world, fx);
        assertEquals(0.5, b.x, 1e-9, "put back");
        // either leaving ends it for both, and the other is told
        s.stop(1, fx);
        assertNull(s.of(1));
        assertNull(s.of(2));
        assertTrue(notices.contains("2:ended"));
        assertFalse(notices.contains("1:ended"));
    }

    @Test
    void waitingTooLongEnds() {
        s.use(a, carry, 0, fx);
        s.tick(60 * 20, world, fx);
        assertNotNull(s.of(1));
        s.tick(60 * 20 + 1, world, fx);
        assertNull(s.of(1));
        assertTrue(notices.contains("1:timeout"));
    }

    @Test
    void leavingTheWorldEndsTheInteraction() {
        s.use(a, carry, 0, fx);
        s.join(b, 1, world, 20, fx);
        bodies.remove(2);
        s.tick(21, world, fx);
        assertNull(s.of(1));
        assertTrue(notices.contains("1:left"));
    }
}
