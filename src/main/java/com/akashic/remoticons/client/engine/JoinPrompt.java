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
 * The button of interaction emotes. Over a player who waits in one, a small key floats; aim at him (within
 * {@link #REACH} blocks) and it grows, with the key and "Segure para entrar", drawn in the middle of his body (like
 * Roblox's
 * proximity prompts); hold the key ({@link #JOIN}, F by default) for
 * {@link #HOLD_TICKS} and the ring fills and the server is asked to let you in. The server checks it all again.
 * Client thread.
 */
public final class JoinPrompt {

    public static final JoinPrompt INSTANCE = new JoinPrompt();

    public static final KeyBinding JOIN = new KeyBinding(
        "remoticons.key.join",
        Keyboard.KEY_F,
        "remoticons.key.category");
    public static final double REACH = 4.5;
    /** Where the prompt floats: the middle of the body, this far over the feet. */
    static final double BODY = 1.0;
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
        // in the middle of his body, like Roblox's proximity prompts, not over his head
        double x = p.lastTickPosX + (p.posX - p.lastTickPosX) * pt - RenderManager.renderPosX;
        double y = p.lastTickPosY + (p.posY - p.lastTickPosY) * pt - RenderManager.renderPosY - p.yOffset + BODY;
        double z = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * pt - RenderManager.renderPosZ;
        RenderManager rm = RenderManager.instance;
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(-rm.playerViewY, 0, 1, 0);
        GL11.glRotatef(rm.playerViewX, 1, 0, 0);
        // the same size on screen near or far (a prompt, not a sign): grows with the distance
        double d = Math.sqrt(x * x + y * y + z * z);
        float s = (float) (0.0042 * Math.max(1.6, d));
        GL11.glScalef(-s, -s, s);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        // drawn over his body: the prompt is never hidden by the player it belongs to
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        FontRenderer font = mc.fontRenderer;
        float keep = Draw.alpha;

        Playing pl = ClientEngine.INSTANCE.playing(p.getEntityId());
        Emote e = pl == null ? null : EmoteRegistry.get(pl.emote);
        String action = I18n.format("remoticons.join.hold");
        String object = e == null ? "" : Emotes.name(e);
        double r = 8;
        double textW = Math.max(
            Draw.width(font, com.akashic.remoticons.client.gui.HdFont.Face.DISPLAY, action) * 1.15,
            Draw.width(font, object) * 0.85);
        double cardW = 2 * r + 7 + textW + 9, cardH = 2 * r + 6;
        // the card opens to the right of the key as he is aimed at; the key stays where it is, centred when alone
        double open = focus;
        double keyX = open * (-cardW / 2 + 3 + r);

        if (open > 0.02) {
            Draw.alpha = keep * (float) open;
            double x0 = keyX - r - 3, y0 = -cardH / 2;
            double x1 = x0 + 2 * r + 6 + (textW + 10) * open;
            Draw.soft(x0, y0, x1, y0 + cardH, 3, 3, 0x66000000);
            Draw.box(x0, y0, x1, y0 + cardH, 1, Draw.fade(Ui.GOLD_DARK, 0.9), 0xE6141B3A, 0xE60C1028);
            double tx = keyX + r + 6;
            if (!object.isEmpty()) {
                GL11.glPushMatrix();
                GL11.glTranslated(tx, -8.2, 0);
                GL11.glScaled(0.85, 0.85, 1);
                Draw.text(font, object, 0, 0, Ui.GOLD, false);
                GL11.glPopMatrix();
            }
            GL11.glPushMatrix();
            GL11.glTranslated(tx, object.isEmpty() ? -4.5 : 0.2, 0);
            GL11.glScaled(1.15, 1.15, 1);
            Draw.heading(font, action, 0, 0, Ui.TEXT_LIGHT, false);
            GL11.glPopMatrix();
        }

        // the key: a round cap with its letter, the ring around it filling while it is held
        Draw.alpha = keep * (0.75f + 0.25f * focus);
        Draw.disc(keyX, 0, r, 0xFFF4ECDA, 0xFFD9C9A3);
        Draw.ring(keyX, 0, r, r + 1.2, Ui.GOLD_DARK);
        Draw.ring(keyX, 0, r + 1.6, r + 3, Draw.fade(0xFF0C1028, 0.6));
        if (fill > 0) Draw.sector(keyX, 0, r + 1.6, r + 3, 0, 360 * fill, Ui.GOLD);
        String key = GameSettings.getKeyDisplayString(JOIN.getKeyCode());
        if (key.length() > 3) key = key.substring(0, 3);
        Draw.centeredHeading(font, 1.25, key, keyX, -4.55, 2 * r, Ui.NAVY, false);
        Draw.alpha = keep;

        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }
}
