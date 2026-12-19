package com.akashic.remoticons.client.engine;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import com.akashic.remoticons.client.Emotes;
import com.akashic.remoticons.client.gui.Draw;
import com.akashic.remoticons.client.gui.Ui;
import com.akashic.remoticons.emote.Emote;
import com.akashic.remoticons.emote.EmoteRegistry;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The button of interaction emotes. Over a player who waits in one, a small button floats; aim at him (within
 * {@link #REACH} blocks) and it grows, with the key and "Segurar"; hold the key ({@link #JOIN}, G by default) for
 * {@link #HOLD_TICKS} and the ring fills and the server is asked to let you in. The server checks it all again.
 * Client thread.
 */
public final class JoinPrompt {

    public static final JoinPrompt INSTANCE = new JoinPrompt();

    public static final KeyBinding JOIN = new KeyBinding(
        "remoticons.key.join",
        Keyboard.KEY_G,
        "remoticons.key.category");
    public static final double REACH = 4.5;
    /** Aimed at: within this angle of the line to his chest. */
    static final double AIM_DEGREES = 14;
    public static final int HOLD_TICKS = 20;

    private int target = Integer.MIN_VALUE;
    private int held;
    private boolean sent;
    /** For the smooth growth of the aimed button. */
    private float focus, lastFocus;

    private JoinPrompt() {}

    public static void register() {
        ClientRegistry.registerKeyBinding(JOIN);
    }

    /** Whether this player waits for someone to join him. */
    private static boolean waiting(EntityPlayer p) {
        Playing pl = ClientEngine.INSTANCE.playing(p.getEntityId());
        return pl != null && pl.waiting && !pl.stopping();
    }

    /** The waiting player the local player aims at, or null. */
    private static EntityPlayer aimed(Minecraft mc) {
        EntityPlayer me = mc.thePlayer;
        Playing mine = ClientEngine.INSTANCE.playing(me.getEntityId());
        if (mine != null && !mine.stopping()) return null;
        Vec3 eye = me.getPosition(1.0F);
        Vec3 look = me.getLookVec();
        EntityPlayer best = null;
        double bestAngle = AIM_DEGREES;
        for (Object o : mc.theWorld.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            if (p == me || !waiting(p)) continue;
            Vec3 to = Vec3
                .createVectorHelper(p.posX - eye.xCoord, p.posY - p.yOffset + 1.1 - eye.yCoord, p.posZ - eye.zCoord);
            double d = to.lengthVector();
            if (d > REACH + 1.2 || d < 1e-3) continue;
            double cos = (to.xCoord * look.xCoord + to.yCoord * look.yCoord + to.zCoord * look.zCoord) / d;
            double angle = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, cos))));
            // close up the body fills more of the view: allow a little more
            double allowed = AIM_DEGREES + Math.toDegrees(Math.atan(0.5 / d));
            if (angle < allowed && angle < bestAngle + 10) {
                if (best == null || angle < bestAngle) {
                    best = p;
                    bestAngle = angle;
                }
            }
        }
        return best;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        lastFocus = focus;
        if (mc.thePlayer == null || mc.theWorld == null) {
            target = Integer.MIN_VALUE;
            return;
        }
        EntityPlayer aimed = mc.currentScreen == null ? aimed(mc) : null;
        int id = aimed == null ? Integer.MIN_VALUE : aimed.getEntityId();
        if (id != target) {
            target = id;
            held = 0;
            sent = false;
        }
        focus = Math.max(0, Math.min(1, focus + (aimed != null ? 0.25f : -0.25f)));
        boolean down = aimed != null && LocalPlayer.down(JOIN);
        if (!down) {
            held = Math.max(0, held - 2);
            sent = false;
            return;
        }
        if (held < HOLD_TICKS) held++;
        if (held >= HOLD_TICKS && !sent) {
            sent = true;
            ClientEngine.INSTANCE.join(id);
        }
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null || mc.gameSettings.hideGUI) return;
        float pt = event.partialTicks;
        for (Object o : mc.theWorld.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            if (p == mc.thePlayer || !waiting(p) || p.getDistanceSqToEntity(mc.thePlayer) > 32 * 32) continue;
            boolean aimed = p.getEntityId() == target;
            float f = aimed ? lastFocus + (focus - lastFocus) * pt : 0;
            float fill = aimed
                ? Math.min(1, (held + (LocalPlayer.down(JOIN) && held < HOLD_TICKS ? pt : 0)) / HOLD_TICKS)
                : 0;
            draw(mc, p, pt, f, fill);
        }
    }

    private void draw(Minecraft mc, EntityPlayer p, float pt, float focus, float fill) {
        double x = p.lastTickPosX + (p.posX - p.lastTickPosX) * pt - RenderManager.renderPosX;
        double y = p.lastTickPosY + (p.posY - p.lastTickPosY) * pt - RenderManager.renderPosY - p.yOffset + 3.35; // the
                                                                                                                  // label
                                                                                                                  // clears
                                                                                                                  // the
                                                                                                                  // name
                                                                                                                  // tag
        double z = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * pt - RenderManager.renderPosZ;
        RenderManager rm = RenderManager.instance;
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(-rm.playerViewY, 0, 1, 0);
        GL11.glRotatef(rm.playerViewX, 1, 0, 0);
        float s = 0.025f;
        GL11.glScalef(-s, -s, s);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        FontRenderer font = mc.fontRenderer;
        double r = 7 + 7 * focus;
        // the plate: navy disc, gold rim, the ring filling as the key is held
        Draw.disc(0, 0, r, Draw.fade(Ui.NAVY_LIGHT, 0.85), Draw.fade(Ui.NAVY, 0.9));
        Draw.ring(0, 0, r, r + 1.5, Ui.GOLD_DARK);
        if (fill > 0) Draw.sector(0, 0, r + 0.2, r + 2.6, 0, 360 * fill, Ui.GOLD);
        String key = GameSettings.getKeyDisplayString(JOIN.getKeyCode());
        if (key.length() > 3) key = key.substring(0, 3);
        float ts = 0.6f + 0.6f * focus;
        GL11.glPushMatrix();
        GL11.glScalef(ts, ts, 1);
        Draw.centeredText(font, key, 0, -3.5, 40, Ui.TEXT_LIGHT, false);
        GL11.glPopMatrix();
        if (focus > 0.05f) {
            Playing pl = ClientEngine.INSTANCE.playing(p.getEntityId());
            Emote e = pl == null ? null : EmoteRegistry.get(pl.emote);
            String label = I18n.format("remoticons.join.hold");
            float alpha = Draw.alpha;
            Draw.alpha = focus;
            Draw.centeredText(font, label, 0, r + 5, 200, Ui.TEXT_LIGHT, true);
            if (e != null) Draw.centeredText(font, Emotes.name(e), 0, -r - 12, 200, Ui.GOLD, true);
            Draw.alpha = alpha;
        }
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }
}
