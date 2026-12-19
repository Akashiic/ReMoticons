package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.akashic.remoticons.body.BipedSolver;
import com.akashic.remoticons.body.Bone;
import com.akashic.remoticons.body.Pose;

class BipedSolverTest {

    /** The vanilla biped standing: points and angles of head, body, arms, legs. */
    static float[][] rest() {
        return new float[][] { { 0, 0, 0, 0.1f, 0.2f, 0 }, { 0, 0, 0, 0, 0, 0 }, { -5, 2, 0, 0, 0, 0 },
            { 5, 2, 0, 0, 0, 0 }, { -1.9f, 12, 0, 0, 0, 0 }, { 1.9f, 12, 0, 0, 0, 0 } };
    }

    static final float Q = (float) (Math.PI / 2);

    @Test
    void anglesPassAsRadians() {
        float[][] p = rest();
        BipedSolver.solve(new Pose().rotate(Bone.RIGHT_ARM, -90, 0, 0), 1, p);
        assertArrayEquals(new float[] { -5, 2, 0, -Q, 0, 0 }, p[BipedSolver.RIGHT_ARM], 1e-5f, "a zombie's arm");
        assertArrayEquals(rest()[BipedSolver.HEAD], p[BipedSolver.HEAD], 0f, "the rest keeps vanilla's");
    }

    @Test
    void theBodyBendsAtTheWaistAndCarriesHeadAndArms() {
        float[][] p = rest();
        // a bow: 90 degrees about x. ModelRenderer space is y down; the waist is 12 px below the neck
        BipedSolver.solve(new Pose().rotate(Bone.BODY, 90, 0, 0), 1, p);
        float[] body = p[BipedSolver.BODY];
        assertEquals(12, body[1], 1e-4f);
        assertEquals(Q, body[3], 1e-5f);
        // the neck goes from 12 px above the waist to 12 px off to one side in z, the shoulders with it
        assertEquals(12, Math.abs(body[2]), 1e-4f);
        float[] head = p[BipedSolver.HEAD];
        assertEquals(body[2], head[2], 1e-4f);
        assertEquals(12, head[1], 1e-4f);
        float[] arm = p[BipedSolver.RIGHT_ARM];
        assertEquals(-5, arm[0], 1e-4f);
        assertEquals(12, arm[1], 1e-4f);
        assertEquals(10, Math.abs(arm[2]), 1e-4f, "the shoulder was 10 px above the waist");
        assertEquals(Q, arm[3], 1e-5f, "the arm turns with the body");
        assertArrayEquals(rest()[BipedSolver.RIGHT_LEG], p[BipedSolver.RIGHT_LEG], 0f, "the legs stay on root");
    }

    @Test
    void aForearmTurnsTheWholeArmByHalf() {
        float[][] p = rest();
        BipedSolver.solve(new Pose().rotate(Bone.RIGHT_FOREARM, -90, 0, 0), 1, p);
        assertEquals(-Q / 2, p[BipedSolver.RIGHT_ARM][3], 1e-5f);
        p = rest();
        BipedSolver.solve(
            new Pose().rotate(Bone.LEFT_ARM, -90, 0, 0)
                .rotate(Bone.LEFT_FOREARM, -60, 0, 0),
            1,
            p);
        assertEquals(-Q - (float) Math.toRadians(30), p[BipedSolver.LEFT_ARM][3], 1e-4f);
    }

    @Test
    void weightBlendsFromVanilla() {
        float[][] p = rest();
        BipedSolver.solve(new Pose().rotate(Bone.HEAD, 0, 0, 0), 0.5f, p);
        assertArrayEquals(new float[] { 0, 0, 0, 0.05f, 0.1f, 0 }, p[BipedSolver.HEAD], 1e-5f);
        p = rest();
        BipedSolver.solve(new Pose().rotate(Bone.HEAD, 90, 0, 0), 0, p);
        assertArrayEquals(rest()[BipedSolver.HEAD], p[BipedSolver.HEAD], 0f);
    }
}
