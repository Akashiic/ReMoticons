package com.akashic.remoticons.client.engine;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import com.akashic.remoticons.body.Pose;
import com.akashic.remoticons.client.FuturaBridge;
import com.akashic.remoticons.engine.Animation;
import com.akashic.remoticons.engine.EmoteDef;
import com.akashic.remoticons.engine.Placement;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Draws the emotes: around each player's draw ({@code RenderPlayerEvent.Pre} to {@code Post}) the whole body is
 * placed by the animation's {@code root} (moved, turned, lifted: a jump, lying down, being carried) and faces the
 * emote's way; the bones are posed by 3D Futura Engine for a player with a YSM model ({@link FuturaBridge}) and by
 * {@code ModelBipedEmoteMixin} with {@link com.akashic.remoticons.body.BipedSolver} for the vanilla one. Both draws
 * happen inside the same matrix, so the root works the same on both. A carry under way is drawn by {@link Carry}.
 * Client thread.
 */
public final class EmoteRender {

    public static final EmoteRender INSTANCE = new EmoteRender();

    /** What a player being drawn right now looks like, for the biped mixin. */
    public static final class Frame {

        public final Pose pose;
        public final float weight;
        boolean pushed;
        /** Posed on a YSM model by a screen's draw: the pose is taken back after it (see {@link #after}). */
        boolean screenPose;

        Frame(Pose pose, float weight) {
            this.pose = pose;
            this.weight = weight;
        }
    }

    private final Map<Entity, Frame> drawing = new IdentityHashMap<>();

    /**
     * Whether this frame's world is drawn: a player drawn after that is drawn by a screen (the inventory), alone and
     * not where he stands. ({@code playerViewY == 180} does not tell: it is also the front view at yaw 0.)
     */
    private boolean worldDrawn;

    private EmoteRender() {}

    /** FML bus: a new frame begins. (Event handlers must be public classes.) */
    public final Frames frames = new Frames();

    public static final class Frames {

        @SubscribeEvent
        public void frame(TickEvent.RenderTickEvent event) {
            if (event.phase == TickEvent.Phase.START) INSTANCE.worldDrawn = false;
        }
    }

    @SubscribeEvent
    public void worldDrawn(RenderWorldLastEvent event) {
        worldDrawn = true;
    }

    /** The frame of a player inside his draw, or null. */
    public static Frame frameOf(Entity e) {
        return e == null ? null : INSTANCE.drawing.get(e);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void before(RenderPlayerEvent.Pre event) {
        EntityPlayer p = event.entityPlayer;
        ClientEngine engine = ClientEngine.INSTANCE;
        // after the world, a screen draws him (the inventory, the editor): there he may show the editor's preview
        Playing pl = worldDrawn ? engine.inScreen(p.getEntityId()) : engine.playing(p.getEntityId());
        if (pl == null) return;
        EmoteDef def = engine.def(pl.emote);
        // waiting in a carry, he walks as always: only the file's @wait, if any, until he picks someone up
        if (pl.poseless(def)) return;
        Animation a = pl.animation(def);
        if (a == null) return;
        double now = engine.now(event.partialRenderTick);
        float w = pl.weight(def, now);
        if (w <= 0) return;
        float t = pl.time(def, now);
        Frame f = new Frame(a.sample(t), w);
        boolean carrying = pl.carrying(def), carried = pl.carried(def);
        // a carry on a YSM model is the model's own carryon:player / carryon:princess (Carry.sync)
        boolean onModel = (carrying || carried) && Carry.onModel(p);
        // in a screen (the inventory) the player is drawn alone, not where he stands: only the bones then
        if (!worldDrawn) {
            if (carried) {
                f.pushed = Carry.place(p, a, t, onModel, event.partialRenderTick);
            } else if (!carrying && !pl.walkingWait(def)) {
                // the carrier walks where he likes (and so does a carry's starter while he waits): drawn where he is
                place(p, pl, def, a, t, w, event.partialRenderTick);
                f.pushed = true;
            }
        }
        // isModelled only tells of players drawn in the world, and in first person the local player is not: a
        // screen's draw (the editor's preview) poses the model anyway; on a vanilla player the pose is never read
        if (!onModel && (worldDrawn || FuturaBridge.isModelled(p))) {
            f.screenPose = FuturaBridge.pose(p, f.pose, w) && worldDrawn;
        }
        drawing.put(p, f);
    }

    /** The name tag is drawn last, after the body: upright over where the player stands, not turned with him. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void nameTag(RenderLivingEvent.Specials.Pre event) {
        Frame f = drawing.get(event.entity);
        if (f != null && f.pushed) {
            GL11.glPopMatrix();
            f.pushed = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void after(RenderPlayerEvent.Post event) {
        Frame f = drawing.remove(event.entityPlayer);
        if (f == null) return;
        if (f.pushed) GL11.glPopMatrix();
        // a preview's pose must not linger into the next frame's world draw (third person, editor open)
        if (f.screenPose) FuturaBridge.clearPose(event.entityPlayer);
    }

    /**
     * Pushes the matrix that moves the draw from where the player stands to where the scene wants him: with the
     * renderer then doing {@code translate(x)} and {@code rotate(180 - body)}, the result is
     * {@code translate(anchor) rotate(180 - yaw) root(t)}.
     */
    private static void place(EntityPlayer p, Playing pl, EmoteDef def, Animation a, float t, float w, float partial) {
        Animation roleAnim = def.animation(pl.role);
        boolean together = def.interaction();
        float[] pos = a.rootOffset(t), rot = a.rootRotation(t);
        float[] pos0 = together ? roleAnim.rootOffset(0) : new float[3];
        float[] rot0 = together ? roleAnim.rootRotation(0) : new float[3];
        for (int k = 0; k < 3; k++) {
            pos[k] = pos0[k] + (pos[k] - pos0[k]) * w;
            rot[k] = rot0[k] + (rot[k] - rot0[k]) * w;
        }
        float body = together ? Placement.roleYaw(pl.yaw, rot0[1]) : pl.yaw;
        p.renderYawOffset = body;
        p.prevRenderYawOffset = body;
        double x = p.lastTickPosX + (p.posX - p.lastTickPosX) * partial - RenderManager.renderPosX;
        double y = p.lastTickPosY + (p.posY - p.lastTickPosY) * partial - RenderManager.renderPosY - p.yOffset;
        double z = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * partial - RenderManager.renderPosZ;
        double ax = together ? pl.x - RenderManager.renderPosX : x;
        double ay = together ? pl.y - RenderManager.renderPosY : y;
        double az = together ? pl.z - RenderManager.renderPosZ : z;
        GL11.glPushMatrix();
        GL11.glTranslated(ax, ay, az);
        GL11.glRotatef(180 - pl.yaw, 0, 1, 0);
        // root in the entity's frame (see Placement): position (-x, y, z) / 16, turns z, -y, -x
        GL11.glTranslatef(-pos[0] / 16f, pos[1] / 16f, pos[2] / 16f);
        GL11.glRotatef(rot[2], 0, 0, 1);
        GL11.glRotatef(-rot[1], 0, 1, 0);
        GL11.glRotatef(-rot[0], 1, 0, 0);
        GL11.glRotatef(-(180 - body), 0, 1, 0);
        GL11.glTranslated(-x, -y, -z);
    }
}
