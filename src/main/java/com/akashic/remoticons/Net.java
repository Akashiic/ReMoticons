package com.akashic.remoticons;

import com.akashic.remoticons.engine.Wire;

import cpw.mods.fml.common.network.FMLEventChannel;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/**
 * The {@code remoticons} channel. FML's channel and not a raw plugin message: FML sits in the connection on Forge and
 * on Crucible alike and hands the channel's packets to the mod, on the main thread, before Bukkit's plugin messaging
 * sees them (3D Futura Engine does the same). A client or server without ReMoticons simply never gets them.
 */
public final class Net {

    public static final String CHANNEL = "remoticons";

    private static FMLEventChannel channel;

    private Net() {}

    /** Creates the channel (both sides, once). */
    public static void init() {
        channel = NetworkRegistry.INSTANCE.newEventDrivenChannel(CHANNEL);
    }

    public static FMLEventChannel channel() {
        return channel;
    }

    /** A fresh packet for a message (a packet is used up when sent: one per player). */
    public static FMLProxyPacket packet(Wire.Message m) {
        return new FMLProxyPacket(Unpooled.wrappedBuffer(Wire.encode(m)), CHANNEL);
    }

    /** The bytes of a packet, without moving its reader index. */
    public static byte[] payload(FMLProxyPacket packet) {
        ByteBuf buf = packet.payload();
        byte[] out = new byte[buf.readableBytes()];
        buf.getBytes(buf.readerIndex(), out);
        return out;
    }
}
