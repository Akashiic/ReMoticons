package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.akashic.remoticons.anim.Ease;
import com.akashic.remoticons.anim.Particles;
import com.akashic.remoticons.anim.Spring;

class AnimTest {

    @Test
    void easesStartAtZeroAndEndAtOne() {
        assertEquals(0, Ease.outBack(0), 1e-9);
        assertEquals(1, Ease.outBack(1), 1e-9);
        assertTrue(Ease.outBack(0.7) > 1, "outBack overshoots");
        assertEquals(1, Ease.outElastic(1), 1e-9);
        assertEquals(1, Ease.outCubic(2), 1e-9);
        assertEquals(0, Ease.progress(10, 10, 0.5, 1), 1e-9);
        assertEquals(0.5, Ease.progress(11, 10, 0.5, 1), 1e-9);
    }

    @Test
    void anglesGoTheShortWay() {
        assertEquals(-45, Ease.angleDelta(0, 315), 1e-9);
        assertEquals(45, Ease.angleDelta(315, 0), 1e-9);
        assertEquals(180, Ease.angleDelta(0, 180), 1e-9);
    }

    @Test
    void approachIsFrameRateIndependent() {
        double a = 0, b = 0;
        for (int i = 0; i < 60; i++) a = Ease.approach(a, 1, 10, 1 / 60.0);
        for (int i = 0; i < 6; i++) b = Ease.approach(b, 1, 10, 1 / 6.0);
        assertEquals(a, b, 1e-9);
    }

    @Test
    void criticallyDampedSpringSettlesWithoutOvershoot() {
        Spring s = new Spring(400, 1);
        double max = 0;
        for (int i = 0; i < 120; i++) {
            s.update(10, 1 / 60.0);
            max = Math.max(max, s.value);
        }
        assertEquals(10, s.value, 1e-3);
        assertTrue(max <= 10 + 1e-6);
        // A long frame does not explode.
        s.snap(0);
        s.update(10, 0.5);
        assertTrue(Math.abs(s.value - 10) < 0.1);
    }

    @Test
    void particlesAgeMoveAndDie() {
        Particles ps = new Particles(3);
        Particles.Particle p = ps.add(0, 0, 10, 0, 1, 1, 0);
        p.gravity = 5;
        ps.update(0.5);
        assertEquals(5, p.x, 1e-9);
        assertTrue(p.y > 0);
        ps.update(0.6);
        assertEquals(0, ps.size());
        for (int i = 0; i < 5; i++) ps.add(0, 0, 0, 0, 1, 1, 0);
        assertEquals(3, ps.size(), "the oldest make room");
        Particles.Particle o = ps.all()
            .get(0);
        o.orbit = 90;
        o.life = 5;
        o.x = 1;
        ps.update(1);
        assertEquals(0, o.x, 1e-9);
        assertEquals(1, o.y, 1e-9);
    }
}
