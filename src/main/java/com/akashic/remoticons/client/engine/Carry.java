package com.akashic.remoticons.client.engine;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import com.akashic.remoticons.client.FuturaBridge;
import com.akashic.remoticons.engine.Animation;
import com.akashic.remoticons.engine.EmoteDef;
import com.akashic.remoticons.engine.Placement;

/**
 * A carry emote on the client ({@link EmoteDef#carry()}), as the mod Carry On does it on 1.20 with Yes Steve Model:
 * the one carried rides the carrier (the server mounted him), and is drawn in the carrier's arms wherever the carrier
 * walks.
 *
 * <ul>
 * <li>On a YSM model (3D Futura Engine, API 9) both play the model's own {@code carryon:player} and
 * {@code carryon:princess}, and the one carried is drawn at futura3d's {@code CARRY_ON_RIDER} from the carrier's
 * feet; on the vanilla body (or an older futura3d) the emote's keyframes pose them, and the carried role's
 * {@code root} is its place in the carrier's frame (his feet, facing his body).</li>
 * <li>The one carried sees from about where his head is drawn: a ridden player lifts his rider by
 * {@code getMountedYOffset} (0.75 of his height, 2.5 blocks up for the rider's eyes), right over his head, so while
 * he carries his rider is put lower and in front of him ({@code EntityMountedOffsetMixin}).</li>
 * </ul>
 * Client thread.
 */
public final class Carry {

    /** Where the eyes of the one carried are, above the carrier's feet (blocks); his head is drawn about there. */
    public static final double RIDER_EYES = 1.35;
    /** And how far in front of the carrier's body (blocks): in his arms, not inside his head. */
    public static final double RIDER_AHEAD = 0.4;

    /** The players whose futura3d carry state this side set, and to what. */
    private static final Map<Integer, Object[]> SET = new HashMap<>();

    private Carry() {}

    /**
     * Whether {@code carrier} carries someone in a carry emote now; then the height {@code getMountedYOffset} should
     * give: his rider's eyes at {@link #RIDER_EYES} above his feet (a rider is placed at
     * {@code posY + getMountedYOffset() + rider.getYOffset()}, and the local player's {@code posY} is his eyes).
     *
     * @return the offset, or NaN when he carries nobody
     */
    public static double mountedYOffset(Entity carrier) {
        // the client's world only: the integrated server of singleplayer and LAN shares the class, and keeps vanilla
        if (!(carrier instanceof EntityPlayer) || carrier.worldObj == null || !carrier.worldObj.isRemote)
            return Double.NaN;
        ClientEngine engine = ClientEngine.INSTANCE;
        Playing p = engine.playing(carrier.getEntityId());
        if (p == null || p.stopping() || !p.carrying(engine.def(p.emote))) return Double.NaN;
        Entity rider = carrier.riddenByEntity;
        if (rider == null) return Double.NaN;
        // rider eyes = carrier.posY + offset + rider.getYOffset() + (eyes over rider.posY: 1.62 - rider.yOffset)
        double riderEyesOverPos = 1.62 - rider.yOffset;
        return RIDER_EYES - carrier.yOffset - rider.getYOffset() - riderEyesOverPos;
    }

    /**
     * Puts the one carried where his eyes go ({@link #mountedYOffset} high, {@link #RIDER_AHEAD} in front of the
     * carrier's body) in place of {@code updateRiderPosition}'s spot on top of the carrier; false when the carrier
     * carries nobody in a carry emote. Only his camera and name tag use this spot: his body is drawn by
     * {@link #place}.
     */
    public static boolean placeRider(Entity carrier) {
        double y = mountedYOffset(carrier);
        if (Double.isNaN(y)) return false;
        Entity rider = carrier.riddenByEntity;
        float body = carrier instanceof EntityLivingBase ? ((EntityLivingBase) carrier).renderYawOffset
            : carrier.rotationYaw;
        double[] at = Placement.ahead(carrier.posX, carrier.posZ, body, RIDER_AHEAD);
        rider.setPosition(at[0], carrier.posY + y + rider.getYOffset(), at[1]);
        return true;
    }

    /** Whether futura3d plays the carry on this player (a YSM model and API 9). */
    static boolean onModel(EntityPlayer p) {
        return FuturaBridge.carriesOn() && FuturaBridge.isModelled(p);
    }

    /**
     * Keeps futura3d's carry state ({@code setCarryOn}) on the players in a carry under way, and takes it off the
     * others. Once a client tick.
     */
    static void sync(Map<Integer, Playing> playing, Map<String, EmoteDef> defs) {
        if (!FuturaBridge.carriesOn()) return;
        Minecraft mc = Minecraft.getMinecraft();
        Map<Integer, String> want = new HashMap<>();
        for (Playing p : playing.values()) {
            EmoteDef def = defs.get(p.emote);
            if (p.stopping() || def == null) continue;
            if (p.carrying(def)) want.put(p.entity, "player");
            else if (p.carried(def)) want.put(p.entity, "princess");
        }
        for (Iterator<Map.Entry<Integer, Object[]>> it = SET.entrySet()
            .iterator(); it.hasNext();) {
            Map.Entry<Integer, Object[]> e = it.next();
            String now = want.get(e.getKey());
            if (now != null && now.equals(e.getValue()[1])) {
                want.remove(e.getKey());
                continue;
            }
            FuturaBridge.setCarryOn((EntityPlayer) e.getValue()[0], null);
            it.remove();
        }
        if (mc.theWorld == null) return;
        for (Map.Entry<Integer, String> e : want.entrySet()) {
            Entity en = mc.theWorld.getEntityByID(e.getKey());
            if (!(en instanceof EntityPlayer)) continue;
            if (FuturaBridge.setCarryOn((EntityPlayer) en, e.getValue()))
                SET.put(e.getKey(), new Object[] { en, e.getValue() });
        }
    }

    /** Takes every carry state this side set off (leaving the server). */
    static void clear() {
        for (Object[] v : SET.values()) FuturaBridge.setCarryOn((EntityPlayer) v[0], null);
        SET.clear();
    }

    /**
     * Pushes the matrix that draws the one carried in the carrier's arms; false (nothing pushed) when he does not
     * ride a player on this client yet. The renderer then does {@code translate(x)} and {@code rotate(180 - body)},
     * where for a rider {@code body} comes from his vehicle ({@link #riderBody}); the result is
     * {@code translate(carrier's feet) rotate(180 - carrier's body)} and then futura3d's rider offset (a YSM model,
     * which
     * plays {@code carryon:princess} itself) or the role's {@code root} (the keyframes).
     */
    static boolean place(EntityPlayer p, Animation a, float t, boolean model, float partial) {
        if (!(p.ridingEntity instanceof EntityPlayer)) return false;
        EntityPlayer c = (EntityPlayer) p.ridingEntity;
        double cx = c.lastTickPosX + (c.posX - c.lastTickPosX) * partial - RenderManager.renderPosX;
        double cy = c.lastTickPosY + (c.posY - c.lastTickPosY) * partial - RenderManager.renderPosY - c.yOffset;
        double cz = c.lastTickPosZ + (c.posZ - c.lastTickPosZ) * partial - RenderManager.renderPosZ;
        float carrierBody = lerpAngle(c.prevRenderYawOffset, c.renderYawOffset, partial);
        double x = p.lastTickPosX + (p.posX - p.lastTickPosX) * partial - RenderManager.renderPosX;
        double y = p.lastTickPosY + (p.posY - p.lastTickPosY) * partial - RenderManager.renderPosY - p.yOffset;
        double z = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * partial - RenderManager.renderPosZ;
        float body = riderBody(p, c, partial);
        float[] rider = model ? FuturaBridge.carryOnRider() : null;
        GL11.glPushMatrix();
        GL11.glTranslated(cx, cy, cz);
        GL11.glRotatef(180 - carrierBody, 0, 1, 0);
        if (rider != null) {
            // up, and forward along the carrier's body (the entity frame's -z)
            GL11.glTranslatef(0, rider[0], -rider[1]);
        } else {
            float[] pos = a.rootOffset(t), rot = a.rootRotation(t);
            GL11.glTranslatef(-pos[0] / 16f, pos[1] / 16f, pos[2] / 16f);
            GL11.glRotatef(rot[2], 0, 0, 1);
            GL11.glRotatef(-rot[1], 0, 1, 0);
            GL11.glRotatef(-rot[0], 1, 0, 0);
        }
        GL11.glRotatef(-(180 - body), 0, 1, 0);
        GL11.glTranslated(-x, -y, -z);
        return true;
    }

    /**
     * The body yaw the renderer gives a player who rides a living entity: his vehicle's, turned toward his head by at
     * most 85 degrees ({@code RendererLivingEntity.doRender}, which futura3d's animator copies).
     */
    static float riderBody(EntityPlayer p, EntityLivingBase vehicle, float partial) {
        float body = lerpAngle(vehicle.prevRenderYawOffset, vehicle.renderYawOffset, partial);
        float head = lerpAngle(p.prevRotationYawHead, p.rotationYawHead, partial);
        float d = MathHelper.wrapAngleTo180_float(head - body);
        if (d < -85) d = -85;
        if (d >= 85) d = 85;
        body = head - d;
        if (d * d > 2500) body += d * 0.2f;
        return body;
    }

    /** {@code RendererLivingEntity.interpolateRotation}. */
    static float lerpAngle(float from, float to, float partial) {
        float d = to - from;
        while (d < -180) d += 360;
        while (d >= 180) d -= 360;
        return from + partial * d;
    }
}
