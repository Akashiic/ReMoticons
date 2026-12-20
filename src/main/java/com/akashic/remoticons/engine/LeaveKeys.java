package com.akashic.remoticons.engine;

/**
 * Which keys end the local player's own emote. Shift and the wheel's key together (Shift+Z by default) end any emote:
 * an interaction for all, a carry for both, whichever side presses them. Shift alone leaves an interaction and a carry
 * alone (the one carried does not get down, the carrier only sneaks); a solo emote still ends as soon as the player
 * walks, jumps or sneaks, since each of them moves the body out of the pose. Pure.
 */
public final class LeaveKeys {

    private LeaveKeys() {}

    /**
     * @param solo     a solo emote (not held, not a carry under way)
     * @param sneak    the sneak key is down
     * @param wheelKey the wheel's key is down
     * @param walk     a movement key (or jump) is down
     * @return whether these keys end the emote
     */
    public static boolean ends(boolean solo, boolean sneak, boolean wheelKey, boolean walk) {
        if (sneak && wheelKey) return true;
        return solo && (sneak || walk);
    }

    /**
     * Whether the wheel's key may open the wheel: not with Shift down, which makes it the key that ends an emote.
     */
    public static boolean opensWheel(boolean sneak) {
        return !sneak;
    }
}
