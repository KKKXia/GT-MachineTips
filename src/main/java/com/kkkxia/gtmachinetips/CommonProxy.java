package com.kkkxia.gtmachinetips;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.cleanroommc.modularui.screen.ModularPanel;
import com.kkkxia.gtmachinetips.cover.CoverMachineTips;
import com.kkkxia.gtmachinetips.cover.ItemMachineTipsCover;
import com.kkkxia.gtmachinetips.cover.MachineTipsCoverIconContainer;
import com.kkkxia.gtmachinetips.item.EngineeringNotebookItem;
import com.kkkxia.gtmachinetips.line.lock.LineEditLockEvents;
import com.kkkxia.gtmachinetips.line.network.BeginCaptureResultMessage;
import com.kkkxia.gtmachinetips.line.network.CaptureResultMessage;
import com.kkkxia.gtmachinetips.line.network.DeleteLineResultMessage;
import com.kkkxia.gtmachinetips.line.network.LineEditLockStateMessage;
import com.kkkxia.gtmachinetips.line.network.LineNetwork;
import com.kkkxia.gtmachinetips.line.network.LineServerTickHandler;
import com.kkkxia.gtmachinetips.line.network.LinesSnapshotMessage;
import com.kkkxia.gtmachinetips.line.network.SaveLineResultMessage;
import com.kkkxia.gtmachinetips.notebook.LineClientState;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.covers.CoverRegistry;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.render.TextureFactory;

public class CommonProxy {

    public static Item engineeringNotebook;
    public static Item machineTipsCover;

    public void preInit(FMLPreInitializationEvent event) {
        Config.load(event);
        LineNetwork.init();
        FMLCommonHandler.instance()
            .bus()
            .register(new LineServerTickHandler());
        FMLCommonHandler.instance()
            .bus()
            .register(new LineEditLockEvents());

        engineeringNotebook = new EngineeringNotebookItem();
        GameRegistry.registerItem(engineeringNotebook, "engineering_notebook");

        // The cover stays registered while its notebook-backed GUI is rebuilt in a later task.
        machineTipsCover = new ItemMachineTipsCover();
        GameRegistry.registerItem(machineTipsCover, "machine_tips_cover");

        IIconContainer coverOverlay = new MachineTipsCoverIconContainer();
        CoverRegistry.registerCover(
            new ItemStack(machineTipsCover),
            TextureFactory.of(Textures.BlockIcons.MACHINE_CASINGS[1][0], TextureFactory.of(coverOverlay)),
            context -> new CoverMachineTips(context, TextureFactory.of(coverOverlay)));
    }

    public void init(FMLInitializationEvent event) {}

    public void postInit(FMLPostInitializationEvent event) {}

    public void serverStarting(FMLServerStartingEvent event) {}

    public void handleLinesSnapshot(LinesSnapshotMessage message) {}

    public void handleSaveLineResult(SaveLineResultMessage message) {}

    public void handleDeleteLineResult(DeleteLineResultMessage message) {}

    public void handleBeginCaptureResult(BeginCaptureResultMessage message) {}

    public void handleCaptureResult(CaptureResultMessage message) {}

    public void handleLineEditLockState(LineEditLockStateMessage message) {}

    public boolean openRecipePool(String recipeMapId) {
        return false;
    }

    public ModularPanel buildNotebookPanel(LineClientState state) {
        return ModularPanel.defaultPanel("engineering_notebook", 540, 340);
    }
}
