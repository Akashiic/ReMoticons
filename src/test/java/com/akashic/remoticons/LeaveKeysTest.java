package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.akashic.remoticons.engine.LeaveKeys;

class LeaveKeysTest {

    @Test
    void shiftAloneLeavesInteractionsAndCarries() {
        assertFalse(LeaveKeys.ends(false, true, false, false));
        assertFalse(LeaveKeys.ends(false, true, false, true));
        assertFalse(LeaveKeys.ends(false, false, true, false));
    }

    @Test
    void shiftZEndsEveryEmote() {
        assertTrue(LeaveKeys.ends(false, true, true, false));
        assertTrue(LeaveKeys.ends(true, true, true, false));
    }

    @Test
    void soloEndsOnAnyMove() {
        assertTrue(LeaveKeys.ends(true, true, false, false));
        assertTrue(LeaveKeys.ends(true, false, false, true));
        assertFalse(LeaveKeys.ends(true, false, true, false));
    }

    @Test
    void wheelStaysShutWithShift() {
        assertFalse(LeaveKeys.opensWheel(true));
        assertTrue(LeaveKeys.opensWheel(false));
    }
}
