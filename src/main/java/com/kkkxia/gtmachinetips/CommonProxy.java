package com.kkkxia.gtmachinetips;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.kkkxia.gtmachinetips.cover.CoverMachineTips;
import com.kkkxia.gtmachinetips.cover.ItemMachineTipsCover;
import com.kkkxia.gtmachinetips.cover.MachineTipsCoverIconContainer;
import com.kkkxia.gtmachinetips.item.MachineTipsTerminal;
import com.kkkxia.gtmachinetips.network.MachineTipsStateSender;
import com.kkkxia.gtmachinetips.network.ServerTaskQueue;
import com.kkkxia.gtmachinetips.network.TipNetwork;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.covers.CoverRegistry;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.render.TextureFactory;

public class CommonProxy {

    public static Item machineTipsTerminal;
    public static Item machineTipsCover;

    // preInit "Run before anything else. Read your config, create blocks, items, etc, and register them with the
    // GameRegistry." (Remove if not needed)
    public void preInit(FMLPreInitializationEvent event) {
        Config.load(event);
        machineTipsTerminal = new MachineTipsTerminal();
        GameRegistry.registerItem(machineTipsTerminal, "machine_tips_terminal");

        machineTipsCover = new ItemMachineTipsCover();
        GameRegistry.registerItem(machineTipsCover, "machine_tips_cover");

        IIconContainer coverOverlay = new MachineTipsCoverIconContainer();
        CoverRegistry.registerCover(
            new ItemStack(machineTipsCover),
            TextureFactory.of(Textures.BlockIcons.MACHINE_CASINGS[1][0], TextureFactory.of(coverOverlay)),
            context -> new CoverMachineTips(context, TextureFactory.of(coverOverlay)));
    }

    // load "Do your mod setup. Build whatever data structures you care about. Register recipes." (Remove if not needed)
    public void init(FMLInitializationEvent event) {
        FMLCommonHandler.instance()
            .bus()
            .register(new TerminalGuiScheduler());
        NetworkRegistry.INSTANCE.registerGuiHandler(GTMachineTips.instance, new TerminalGuiHandler());
        FMLCommonHandler.instance()
            .bus()
            .register(new ServerTaskQueue());
        FMLCommonHandler.instance()
            .bus()
            .register(new MachineTipsStateSender.LoginListener());
        TipNetwork.initCommon();
    }

    // postInit "Handle interaction with other mods, complete your setup based on this." (Remove if not needed)
    public void postInit(FMLPostInitializationEvent event) {}

    // register server commands in this event handler (Remove if not needed)
    public void serverStarting(FMLServerStartingEvent event) {}
}
