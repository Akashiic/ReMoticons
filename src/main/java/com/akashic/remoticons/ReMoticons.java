package com.akashic.remoticons;

import java.io.File;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.akashic.remoticons.server.EmoteCommand;
import com.akashic.remoticons.server.ServerConfig;
import com.akashic.remoticons.server.ServerEngine;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.network.NetworkCheckHandler;
import cpw.mods.fml.relauncher.Side;

/**
 * ReMoticons: the emote wheel (client) and the emote engine (server). Either side may lack the mod: a vanilla
 * client joins a server with it (it just sees no emotes), and a client with it joins any server.
 */
@Mod(
    modid = ReMoticons.MODID,
    name = "ReMoticons",
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.7.10]",
    acceptableRemoteVersions = "*")
public class ReMoticons {

    public static final String MODID = "remoticons";
    public static final Logger LOG = LogManager.getLogger(MODID);

    @SidedProxy(
        clientSide = "com.akashic.remoticons.client.ClientProxy",
        serverSide = "com.akashic.remoticons.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Net.init();
        ServerConfig.load(new File(event.getModConfigurationDirectory(), "remoticons-server.cfg"));
        ServerEngine.Events.register();
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        ServerEngine.start(event.getServer());
        event.registerServerCommand(new EmoteCommand());
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        ServerEngine.stop();
    }

    /** Any remote side is fine, with or without ReMoticons. */
    @NetworkCheckHandler
    public boolean accepts(Map<String, String> remoteMods, Side side) {
        return true;
    }
}
