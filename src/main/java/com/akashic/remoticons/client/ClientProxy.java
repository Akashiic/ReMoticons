package com.akashic.remoticons.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;

import com.akashic.remoticons.CommonProxy;
import com.akashic.remoticons.client.gui.Ui;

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
