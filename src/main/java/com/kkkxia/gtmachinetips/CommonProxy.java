package com.kkkxia.gtmachinetips;

import net.minecraft.item.Item;
import net.minecraftforge.common.MinecraftForge;

import com.kkkxia.gtmachinetips.item.MachineTipsTerminal;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.registry.GameRegistry;

public class CommonProxy {

    public static Item machineTipsTerminal;

    // preInit "Run before anything else. Read your config, create blocks, items, etc, and register them with the
    // GameRegistry." (Remove if not needed)
    public void preInit(FMLPreInitializationEvent event) {
        machineTipsTerminal = new MachineTipsTerminal();
        GameRegistry.registerItem(machineTipsTerminal, "machine_tips_terminal");
    }

    // load "Do your mod setup. Build whatever data structures you care about. Register recipes." (Remove if not needed)
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new TerminalInteractionHandler());
        FMLCommonHandler.instance()
            .bus()
            .register(new TerminalGuiScheduler());
        NetworkRegistry.INSTANCE.registerGuiHandler(GTMachineTips.instance, new TerminalGuiHandler());
    }

    // postInit "Handle interaction with other mods, complete your setup based on this." (Remove if not needed)
    public void postInit(FMLPostInitializationEvent event) {}

    // register server commands in this event handler (Remove if not needed)
    public void serverStarting(FMLServerStartingEvent event) {}
}
