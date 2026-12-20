package com.akashic.remoticons.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraftforge.common.MinecraftForge;

import com.akashic.remoticons.CommonProxy;
import com.akashic.remoticons.client.engine.ClientEngine;
import com.akashic.remoticons.client.engine.EmoteRender;
import com.akashic.remoticons.client.engine.JoinPrompt;
import com.akashic.remoticons.client.engine.LocalPlayer;
import com.akashic.remoticons.client.gui.Ui;
import com.akashic.remoticons.client.gui.WheelAfterglow;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        WheelConfig.load(event.getSuggestedConfigurationFile());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        KeyHandler.register();
        JoinPrompt.register();
        MinecraftForge.EVENT_BUS.register(WheelAfterglow.EVENTS);
        MinecraftForge.EVENT_BUS.register(EmoteRender.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(EmoteRender.INSTANCE.frames);
        MinecraftForge.EVENT_BUS.register(JoinPrompt.INSTANCE);
        ClientEngine.Events.register();
        FMLCommonHandler.instance()
            .bus()
            .register(LocalPlayer.INSTANCE);
        MinecraftForge.EVENT_BUS.register(LocalPlayer.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(JoinPrompt.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(new KeyHandler());
        IResourceManager rm = Minecraft.getMinecraft()
            .getResourceManager();
        if (rm instanceof IReloadableResourceManager) {
            ((IReloadableResourceManager) rm).registerReloadListener(Ui.RELOAD);
        }
    }
}
