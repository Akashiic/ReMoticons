package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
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
        boolean free = true, alive = true;
        int dim;
        int vehicle = -1;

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
            return free && alive && vehicle < 0;
        }

        @Override
        public boolean alive() {
            return alive;
        }

        @Override
        public int vehicle() {
            return vehicle;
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

        @Override
        public void mount(Sessions.Actor rider, Sessions.Actor carrier) {
            ((Body) rider).vehicle = carrier.entity();
            mounts.add(rider.entity() + ">" + carrier.entity());
        }

        @Override
        public void dismount(int rider, int carrier) {
            Body r = bodies.get(rider);
            if (r != null && r.vehicle == carrier) r.vehicle = -1;
            mounts.add(rider + "<" + carrier);
        }
    };
    final List<String> mounts = new ArrayList<>();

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
    void aCarryMountsTheOneWhoJoinsAndLetsTheCarrierWalk() {
        EmoteDef colo = carry.withCarry(true);
        assertTrue(colo.carry());
        s.use(a, colo, 0, fx);
        assertTrue(
            s.of(1)
                .waiting());
        a.x += 2;
        s.tick(2, world, fx);
        assertEquals(2.5, a.x, 1e-9, "not held while he waits: he walks freely");
        assertNotNull(s.of(1), "walking does not end the wait");
        room = false; // no room to stand is no matter: he is carried
        s.join(b, 1, world, 10, fx);
        assertEquals(Arrays.asList("2>1"), mounts);
        Sessions.Session w = s.of(2);
        assertFalse(w.waiting());
        assertEquals(10, w.since());
        assertEquals(2.5, b.x, 1e-9, "not placed: the ride places him");
        // the carrier walks off with him: nothing ends, nobody is put back
        a.x += 10;
        a.z -= 7;
        s.tick(200, world, fx);
        assertSame(w, s.of(1));
        assertEquals(12.5, a.x, 1e-9);
        // the one carried sneaks: vanilla dismounts him, the carry ends and he is put down
        b.vehicle = -1;
        s.tick(201, world, fx);
        assertNull(s.of(1));
        assertNull(s.of(2));
        assertEquals(Arrays.asList("2>1", "2<1"), mounts);
        assertTrue(notices.contains("1:left"));
    }

    /** Effects that can bring the one carried to the carrier, as a teleport does. */
    final List<String> brought = new ArrayList<>();
    boolean bringWorks = true;
    final Sessions.Effects follow = new Sessions.Effects() {

        @Override
        public void place(Sessions.Actor actor, double x, double y, double z, float yaw) {
            fx.place(actor, x, y, z, yaw);
        }

        @Override
        public void notice(int entity, String key, String arg) {
            fx.notice(entity, key, arg);
        }

        @Override
        public void mount(Sessions.Actor rider, Sessions.Actor carrier) {
            fx.mount(rider, carrier);
        }

        @Override
        public void dismount(int rider, int carrier) {
            fx.dismount(rider, carrier);
        }

        @Override
        public boolean bring(Sessions.Actor rider, Sessions.Actor carrier) {
            brought.add(rider.entity() + ">" + carrier.entity());
            if (!bringWorks) return false;
            Body r = (Body) rider, c = (Body) carrier;
            r.dim = c.dim;
            r.x = c.x;
            r.y = c.y;
            r.z = c.z;
            return true;
        }
    };

    /** a carries b (b rides him), from tick 10. */
    private Sessions.Session carrying() {
        EmoteDef colo = carry.withCarry(true);
        s.use(a, colo, 0, follow);
        s.join(b, 1, world, 10, follow);
        assertEquals(1, b.vehicle);
        assertTrue(s.carried(2));
        assertFalse(s.carried(1));
        assertTrue(s.carrying(1));
        return s.of(1);
    }

    @Test
    void theCarrierTeleportingTakesTheOneCarriedAlong() {
        Sessions.Session w = carrying();
        // a teleports to another world: the server ejects b, who stays behind
        s.carrierMoved(1, 20);
        b.vehicle = -1;
        a.dim = 7;
        a.x = 500;
        s.tick(21, world, follow);
        assertEquals(Arrays.asList("2>1"), brought);
        assertSame(w, s.of(2), "the carry goes on");
        assertEquals(7, b.dim);
        // the next tick he is in the carrier's arms again
        s.tick(22, world, follow);
        assertEquals(1, b.vehicle);
        assertSame(w, s.of(1));
        assertFalse(notices.contains("1:left") || notices.contains("2:left"), "nobody is told the carry ended");
    }

    @Test
    void aShortTeleportOfTheCarrierStillRemounts() {
        Sessions.Session w = carrying();
        // a jumps 2 blocks (a /tp close by): b, ejected, is still close, but it was a teleport
        s.carrierMoved(1, 20);
        b.vehicle = -1;
        b.x = a.x + 2;
        s.tick(21, world, follow);
        assertEquals(1, b.vehicle);
        assertSame(w, s.of(2));
        assertTrue(brought.isEmpty());
    }

    @Test
    void theOneCarriedMovedAwayIsBroughtBack() {
        Sessions.Session w = carrying();
        // a mod teleported b away without asking anyone (no event to cancel): he is brought back
        b.vehicle = -1;
        b.x += 300;
        s.tick(30, world, follow);
        assertEquals(Arrays.asList("2>1"), brought);
        s.tick(31, world, follow);
        assertEquals(1, b.vehicle);
        assertSame(w, s.of(2));
    }

    @Test
    void aRefusedBringEndsTheCarry() {
        carrying();
        bringWorks = false; // another plugin said no (a protected region)
        b.vehicle = -1;
        a.dim = 3;
        s.tick(30, world, follow);
        assertNull(s.of(1));
        assertNull(s.of(2));
        assertTrue(notices.contains("1:left"));
    }

    @Test
    void aBringThatNeverLandsGivesUp() {
        carrying();
        bringWorks = false;
        Sessions.Effects lost = new Sessions.Effects() {

            @Override
            public void place(Sessions.Actor actor, double x, double y, double z, float yaw) {}

            @Override
            public void notice(int entity, String key, String arg) {
                fx.notice(entity, key, arg);
            }

            @Override
            public void mount(Sessions.Actor rider, Sessions.Actor carrier) {}

            @Override
            public void dismount(int rider, int carrier) {}

            @Override
            public boolean bring(Sessions.Actor rider, Sessions.Actor carrier) {
                brought.add("try");
                return true; // says yes, but he never arrives
            }
        };
        b.vehicle = -1;
        a.x += 100;
        for (int t = 30; t < 40; t++) s.tick(t, world, lost);
        assertEquals(3, brought.size());
        assertNull(s.of(2));
    }

    @Test
    void gettingDownCloseByStillEnds() {
        carrying();
        // a modified client sneaks: he gets down next to the carrier, no teleport: it ends as before
        b.vehicle = -1;
        b.x = a.x + 0.5;
        s.tick(200, world, follow);
        assertNull(s.of(2));
        assertTrue(brought.isEmpty());
    }

    @Test
    void theCarrierStoppingPutsTheOtherDown() {
        EmoteDef colo = carry.withCarry(true);
        s.use(a, colo, 0, fx);
        s.join(b, 1, world, 10, fx);
        s.stop(1, fx);
        assertEquals(-1, b.vehicle);
        assertEquals(Arrays.asList("2>1", "2<1"), mounts);
        assertTrue(notices.contains("2:ended"));
        // and a carrier who dies, or rides off, ends it the same way
        s.use(a, colo, 100, fx);
        s.join(b, 1, world, 110, fx);
        a.alive = false;
        s.tick(111, world, fx);
        assertNull(s.of(2));
        assertEquals(-1, b.vehicle);
    }

    @Test
    void aCarryWaitsLikeAnyInteractionAndCannotCarryOneWhoRides() {
        EmoteDef colo = carry.withCarry(true);
        s.use(a, colo, 0, fx);
        b.vehicle = 99;
        s.join(b, 1, world, 5, fx);
        assertTrue(notices.contains("2:busy"));
        assertTrue(mounts.isEmpty());
        assertTrue(
            s.of(1)
                .waiting());
        assertFalse(
            dance.withCarry(true)
                .carry(),
            "a solo emote cannot carry");
    }

    @Test
    void theCarrierMayPickSomeoneUpWithAClick() {
        EmoteDef colo = carry.withCarry(true);
        // not waiting in a carry: nothing happens, he is told why
        assertFalse(s.grab(a, 2, world, 0, fx));
        assertTrue(notices.contains("1:grab_not_waiting"));
        s.use(b, wave, 0, fx); // the other is in a solo emote: it ends, he is picked up anyway
        s.use(a, colo, 1, fx);
        // too far, then himself, then someone gone: the carrier is told, the other is not
        assertFalse(s.grab(a, 3, world, 2, fx));
        assertTrue(notices.contains("1:grab_too_far"));
        assertFalse(notices.contains("3:too_far"));
        assertFalse(s.grab(a, 1, world, 2, fx));
        assertFalse(s.grab(a, 77, world, 2, fx));
        assertTrue(notices.contains("1:grab_gone"));
        assertTrue(s.grab(a, 2, world, 3, fx));
        assertEquals(Arrays.asList("2>1"), mounts);
        Sessions.Session w = s.of(1);
        assertSame(w, s.of(2));
        assertFalse(w.waiting());
        // a second one cannot be picked up, and the carry ends as any carry: the one carried sneaks
        c.x = 1;
        c.z = 1;
        assertFalse(s.grab(a, 3, world, 4, fx));
        assertTrue(notices.contains("1:grab_not_waiting"));
        b.vehicle = -1;
        s.tick(5, world, fx);
        assertNull(s.of(1));
        assertEquals(Arrays.asList("2>1", "2<1"), mounts);
    }

    @Test
    void theStarterOfAForcedEmotePullsSomeoneIntoItsNextRole() {
        EmoteDef forced = carry.withForced(true);
        assertTrue(forced.forced());
        assertTrue(forced.grabbable());
        assertFalse(forced.carry());
        assertFalse(
            wave.withForced(true)
                .forced(),
            "a solo emote cannot be forced");
        // a plain interaction lets nobody be pulled in
        s.use(a, carry, 0, fx);
        assertFalse(s.grab(a, 2, world, 1, fx));
        assertTrue(notices.contains("1:grab_not_waiting"));
        s.stop(1, fx);
        s.use(a, forced, 100, fx);
        assertFalse(s.grab(a, 3, world, 101, fx));
        assertTrue(notices.contains("1:pull_too_far"));
        assertFalse(notices.contains("3:too_far"));
        room = false;
        assertFalse(s.grab(a, 2, world, 102, fx));
        assertTrue(notices.contains("1:pull_no_room"));
        room = true;
        assertTrue(s.grab(a, 2, world, 103, fx));
        Sessions.Session w = s.of(1);
        assertSame(w, s.of(2));
        assertFalse(w.waiting(), "every role taken: it starts");
        assertTrue(mounts.isEmpty(), "nobody rides in a forced emote");
        // the one pulled in is put at his role's place, as if he had joined
        double[] spot = w.spot("carried");
        assertEquals(spot[0], b.x, 1e-9);
        assertEquals(spot[2], b.z, 1e-9);
        // and leaves the usual way, which ends it for both
        s.stop(2, fx);
        assertNull(s.of(1));
    }

    @Test
    void nobodyIsPickedUpOutOfHisOwnInteractionOrARide() {
        EmoteDef colo = carry.withCarry(true);
        s.use(a, colo, 0, fx);
        s.use(b, carry, 0, fx); // b waits in an interaction of his own
        assertFalse(s.grab(a, 2, world, 1, fx));
        assertTrue(notices.contains("1:grab_busy"));
        s.stop(2, fx);
        b.vehicle = 99;
        assertFalse(s.grab(a, 2, world, 2, fx));
        assertTrue(mounts.isEmpty());
        // only the carrier picks up: one who started a plain interaction cannot
        s.stop(1, fx);
        b.vehicle = -1;
        s.use(a, carry, 100, fx);
        assertFalse(s.grab(a, 2, world, 101, fx));
        assertTrue(mounts.isEmpty());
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
