package com.akashic.remoticons.wheel;

/**
 * Which part of a radial wheel a point is over. Slot 0 is at the top, the others follow clockwise; each slot covers
 * {@code 360 / slots} degrees centred on its direction. Screen coordinates: y grows downwards.
 */
public final class WheelGeometry {

    /** The point is over the centre button. */
    public static final int CENTER = -1;
    /** The point is too far from the wheel to choose anything (only with a finite reach). */
    public static final int NONE = -2;

    private WheelGeometry() {}

    /** Angle of the point, in degrees clockwise from straight up, in [0, 360). */
    public static double angle(double dx, double dy) {
        double a = Math.toDegrees(Math.atan2(dx, -dy));
        return a < 0 ? a + 360 : a;
    }

    /** The slot whose direction is nearest the point's angle. */
    public static int slotAtAngle(double degrees, int slots) {
        double step = 360.0 / slots;
        double a = ((degrees % 360) + 360) % 360;
        return (int) Math.floor((a + step / 2) / step) % slots;
    }

    /**
     * The slot under the point, {@link #CENTER} inside the centre button, {@link #NONE} past {@code reach}. A radial
     * menu keeps choosing by direction past its rim, so pass {@code Double.POSITIVE_INFINITY} as reach for the wheel
     * opened by the key.
     */
    public static int hit(double dx, double dy, double centerRadius, double reach, int slots) {
        double d = Math.sqrt(dx * dx + dy * dy);
        if (d < centerRadius) return CENTER;
        if (d > reach) return NONE;
        return slotAtAngle(angle(dx, dy), slots);
    }

    /** Direction of the middle of a slot, in degrees clockwise from up. */
    public static double slotCenterAngle(int slot, int slots) {
        return slot * 360.0 / slots;
    }

    /** X offset from the wheel's centre of a point at {@code radius} in the middle of the slot. */
    public static double slotX(int slot, int slots, double radius) {
        return Math.sin(Math.toRadians(slotCenterAngle(slot, slots))) * radius;
    }

    /** Y offset (screen, downwards) from the wheel's centre of a point at {@code radius} in the middle of the slot. */
    public static double slotY(int slot, int slots, double radius) {
        return -Math.cos(Math.toRadians(slotCenterAngle(slot, slots))) * radius;
    }
}
