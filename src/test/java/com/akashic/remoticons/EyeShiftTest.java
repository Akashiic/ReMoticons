package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.akashic.remoticons.body.EyeShift;

class EyeShiftTest {

    private static final double E = 1e-6;

    @Test
    void restingEyesAreOverTheFeet() {
        double[] v = EyeShift.eyes(37, null, null, null);
        assertEquals(0, v[0], E);
        assertEquals(EyeShift.EYES, v[1], E);
        assertEquals(0, v[2], E);
    }

    @Test
    void sittingLowersTheEyesByTheRoot() {
        // the sample "sentar": root y -11 px
        double[] v = EyeShift.eyes(0, new float[] { 0, -11, 0 }, null, new float[] { -5, 0, 0 });
        assertEquals(EyeShift.EYES - 11 / 16.0, v[1], 0.01);
    }

    @Test
    void bowingForwardMovesTheEyesWhereThePlayerFaces() {
        // a bend of the body at the waist, as sneaking does (positive x): forward and down
        for (float yaw : new float[] { 0, 90, 180, -90, 33 }) {
            double[] v = EyeShift.eyes(yaw, null, null, new float[] { 60, 0, 0 });
            double fx = -Math.sin(Math.toRadians(yaw)), fz = Math.cos(Math.toRadians(yaw));
            double ahead = v[0] * fx + v[2] * fz;
            double len = EyeShift.EYES - 0.75;
            assertEquals(len * Math.sin(Math.toRadians(60)), ahead, E, "ahead at yaw " + yaw);
            assertEquals(0.75 + len * Math.cos(Math.toRadians(60)), v[1], E);
        }
    }

    @Test
    void rootMovesInTheSceneFrame() {
        // the root's z goes the way EmoteRender draws it: (-x, y, z) / 16 in the frame turned by 180 - yaw
        double[] v = EyeShift.eyes(0, new float[] { 0, 0, 16 }, null, null);
        assertEquals(-1, v[2], E, "at yaw 0, +z in the file is toward -z in the world (behind the player)");
        double[] w = EyeShift.eyes(0, new float[] { 16, 0, 0 }, null, null);
        assertEquals(1, w[0], E);
    }

    @Test
    void lyingBackPutsTheEyesNearTheGround() {
        // the root turned 90 degrees about x (lying on the back) brings the eyes down to the waist's height or lower
        double[] v = EyeShift.eyes(0, null, new float[] { 90, 0, 0 }, null);
        assertTrue(v[1] < 0.1, "eyes at " + v[1]);
    }
}
