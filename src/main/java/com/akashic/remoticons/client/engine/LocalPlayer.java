package com.akashic.remoticons.client.engine;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.MouseEvent;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.akashic.remoticons.client.KeyHandler;
import com.akashic.remoticons.engine.EmoteDef;
import com.akashic.remoticons.engine.LeaveKeys;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The local player's own emote. A solo emote ends as soon as he walks, jumps or sneaks (he asks the server, and lets
 * go of the pose at once). In an interaction, or waiting for one, he is held: the movement keys do nothing, and
 * Shift+Z (Sneak with the wheel's key) leaves (it ends the interaction for all). In a carry under way nobody is held:
 * the carrier walks with the other in his arms, the one carried rides; Shift+Z ends it for either
 * ({@link LeaveKeys}). Shift alone does not: the one carried has his Sneak binding held up, since a rider who sneaks is
 * dismounted by vanilla on the server. Waiting in a carry emote he is not held either (he walks freely, with no pose,
 * until he picks someone up), and a click on another player asks the server to
 * pick that player up ({@link #onClick}; the server decides who may).
 *
 * <p>
 * Held the way Kunftig holds a player at a ship's helm ({@code MoveKeys}), because the modpack's mods replace
 * {@code player.movementInput} every tick (the Aether): the game's movement key bindings are unpressed at both ends of
 * the tick and after every key and mouse event, and their real state is read from LWJGL. Client thread.
 */
public final class LocalPlayer {

    public static final LocalPlayer INSTANCE = new LocalPlayer();

    private boolean holding;
    /** Whether the Sneak binding is held up (the local player is carried). */
    private boolean riding;
    /** The keys that were already down when the emote began: they do not stop it until let go once. */
    private boolean armed;
    private int lastEntityEmote = Integer.MIN_VALUE;
    private double lastStart = Double.NaN;

    private LocalPlayer() {}

    private static KeyBinding[] moving(GameSettings s) {
        return new KeyBinding[] { s.keyBindForward, s.keyBindBack, s.keyBindLeft, s.keyBindRight, s.keyBindJump };
    }

    public static boolean down(KeyBinding b) {
        int code = b == null ? 0 : b.getKeyCode();
        if (code < 0) {
            int button = code + 100;
            return button >= 0 && button < Mouse.getButtonCount() && Mouse.isButtonDown(button);
        }
        return code > 0 && code < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(code);
    }

    /** The emote the local player is in, or null. */
    private static Playing mine() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return null;
        Playing p = ClientEngine.INSTANCE.playing(mc.thePlayer.getEntityId());
        return p == null || p.stopping() ? null : p;
    }

    private void update() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings == null) return;
        Playing p = mine();
        EmoteDef def = p == null ? null : ClientEngine.INSTANCE.def(p.emote);
        boolean hold = p != null && p.held(def);
        GameSettings s = mc.gameSettings;
        if (hold) {
            for (KeyBinding b : moving(s)) KeyBinding.setKeyBindState(b.getKeyCode(), false);
            mc.thePlayer.motionX = 0;
            mc.thePlayer.motionZ = 0;
        } else if (holding && mc.currentScreen == null) {
            for (KeyBinding b : moving(s)) KeyBinding.setKeyBindState(b.getKeyCode(), down(b));
        }
        holding = hold;
        // Carried, Sneak is kept from the game: vanilla dismounts a rider who sneaks (EntityPlayer.updateRidden on the
        // server, told by the rider's input packet), and getting down is Shift+Z now. Unpressed at the binding, which
        // every movementInput reads (the Aether's own too).
        boolean ride = p != null && p.carried(def);
        if (ride) {
            KeyBinding.setKeyBindState(s.keyBindSneak.getKeyCode(), false);
        } else if (riding && mc.currentScreen == null) {
            KeyBinding.setKeyBindState(s.keyBindSneak.getKeyCode(), down(s.keyBindSneak));
        }
        riding = ride;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onTick(TickEvent.ClientTickEvent event) {
        update();
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        Playing p = mine();
        if (p == null) {
            lastEntityEmote = Integer.MIN_VALUE;
            return;
        }
        if (p.entity != lastEntityEmote || p.start != lastStart) {
            // a new emote: keys already held when it began count only once they are let go
            lastEntityEmote = p.entity;
            lastStart = p.start;
            armed = false;
        }
        if (mc.currentScreen != null) return;
        EmoteDef def = ClientEngine.INSTANCE.def(p.emote);
        GameSettings s = mc.gameSettings;
        boolean sneak = down(s.keyBindSneak);
        boolean walk = false;
        for (KeyBinding b : moving(s)) walk |= down(b);
        boolean free = !p.held(def) && !p.walks(def);
        boolean ends = LeaveKeys.ends(free, sneak, KeyHandler.isWheelKeyDown(), walk);
        if (!armed) {
            armed = !ends;
            return;
        }
        if (ends) ClientEngine.INSTANCE.stopMine();
    }

    /**
     * Waiting to carry someone (or in a forced interaction, {@link EmoteDef#forced()}), a click (either button) on a
     * player asks to take him in, and does nothing else: no blow, no use of the held item. Forge's bus.
     */
    @SubscribeEvent
    public void onClick(MouseEvent event) {
        if (!event.buttonstate || (event.button != 0 && event.button != 1)) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null || mc.thePlayer == null) return;
        Playing p = mine();
        if (p == null || !p.waiting) return;
        EmoteDef def = ClientEngine.INSTANCE.def(p.emote);
        if (def == null || !def.grabbable()
            || !def.carrier()
                .equals(p.role))
            return;
        MovingObjectPosition hit = mc.objectMouseOver;
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.ENTITY
            || !(hit.entityHit instanceof EntityPlayer)) return;
        ClientEngine.INSTANCE.grab(hit.entityHit.getEntityId());
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onKey(InputEvent.KeyInputEvent event) {
        if (holding || riding) update();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onMouse(InputEvent.MouseInputEvent event) {
        if (holding || riding) update();
    }
}
