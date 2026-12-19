package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.akashic.remoticons.wheel.WheelGeometry;

class WheelGeometryTest {

    @Test
    void slotsGoClockwiseFromTheTop() {
        assertEquals(0, WheelGeometry.hit(0, -50, 10, Double.POSITIVE_INFINITY, 8));
        assertEquals(1, WheelGeometry.hit(40, -40, 10, Double.POSITIVE_INFINITY, 8));
        assertEquals(2, WheelGeometry.hit(50, 0, 10, Double.POSITIVE_INFINITY, 8));
        assertEquals(4, WheelGeometry.hit(0, 50, 10, Double.POSITIVE_INFINITY, 8));
        assertEquals(6, WheelGeometry.hit(-50, 0, 10, Double.POSITIVE_INFINITY, 8));
        assertEquals(7, WheelGeometry.hit(-40, -40, 10, Double.POSITIVE_INFINITY, 8));
    }

    @Test
    void eachSlotCoversHalfAStepOnEachSide() {
        assertEquals(0, WheelGeometry.slotAtAngle(22.4, 8));
        assertEquals(1, WheelGeometry.slotAtAngle(22.6, 8));
        assertEquals(0, WheelGeometry.slotAtAngle(337.6, 8));
        assertEquals(7, WheelGeometry.slotAtAngle(337.4, 8));
        assertEquals(0, WheelGeometry.slotAtAngle(-10, 8));
    }

    @Test
    void centerAndReach() {
        assertEquals(WheelGeometry.CENTER, WheelGeometry.hit(3, 4, 10, 100, 8));
        assertEquals(WheelGeometry.NONE, WheelGeometry.hit(0, -101, 10, 100, 8));
        assertEquals(0, WheelGeometry.hit(0, -1000, 10, Double.POSITIVE_INFINITY, 8));
    }

    @Test
    void slotCentresAreWhereTheHitTestPutsThem() {
        for (int s = 0; s < 8; s++) {
            double x = WheelGeometry.slotX(s, 8, 60), y = WheelGeometry.slotY(s, 8, 60);
            assertEquals(s, WheelGeometry.hit(x, y, 10, 100, 8));
        }
    }
}
