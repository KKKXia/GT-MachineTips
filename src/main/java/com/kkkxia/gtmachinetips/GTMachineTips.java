package com.kkkxia.gtmachinetips;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;

@Mod(
    modid = GTMachineTips.MODID,
    version = Tags.VERSION,
    name = "GT-MachineTips",
    dependencies = "required-after:gregtech;" + "required-after:modularui2;"
        + "after:appliedenergistics2;"
        + "required-after:NotEnoughItems",
    acceptedMinecraftVersions = "[1.7.10]")
public class GTMachineTips {

    public static final String MODID = "gtmachinetips";
    public static final Logger LOG = LogManager.getLogger(MODID);

    @Mod.Instance(GTMachineTips.MODID)
    public static GTMachineTips instance;

    @SidedProxy(
        clientSide = "com.kkkxia.gtmachinetips.ClientProxy",
        serverSide = "com.kkkxia.gtmachinetips.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    // preInit "Run before anything else. Read your config, create blocks, items, etc, and register them with the
    // GameRegistry." (Remove if not needed)
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }

    @Mod.EventHandler
    // load "Do your mod setup. Build whatever data structures you care about. Register recipes." (Remove if not needed)
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    // postInit "Handle interaction with other mods, complete your setup based on this." (Remove if not needed)
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    @Mod.EventHandler
    // register server commands in this event handler (Remove if not needed)
    public void serverStarting(FMLServerStartingEvent event) {
        proxy.serverStarting(event);
    }
}
