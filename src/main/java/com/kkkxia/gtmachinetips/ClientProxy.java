package com.kkkxia.gtmachinetips;

import net.minecraftforge.common.MinecraftForge;

import com.cleanroommc.modularui.screen.ModularPanel;
import com.kkkxia.gtmachinetips.client.nei.NeiNotebookIntegration;
import com.kkkxia.gtmachinetips.line.network.BeginCaptureResultMessage;
import com.kkkxia.gtmachinetips.line.network.CaptureResultMessage;
import com.kkkxia.gtmachinetips.line.network.DeleteLineResultMessage;
import com.kkkxia.gtmachinetips.line.network.LineClientDisconnectHandler;
import com.kkkxia.gtmachinetips.line.network.LineClientTickHandler;
import com.kkkxia.gtmachinetips.line.network.LineEditLockStateMessage;
import com.kkkxia.gtmachinetips.line.network.LinesSnapshotMessage;
import com.kkkxia.gtmachinetips.line.network.SaveLineResultMessage;
import com.kkkxia.gtmachinetips.notebook.LineClientState;
import com.kkkxia.gtmachinetips.notebook.ui.NotebookPanel;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        FMLCommonHandler.instance()
            .bus()
            .register(new LineClientTickHandler());
        FMLCommonHandler.instance()
            .bus()
            .register(new LineClientDisconnectHandler());
        MinecraftForge.EVENT_BUS.register(new NeiNotebookIntegration());
    }

    @Override
    public void handleLinesSnapshot(LinesSnapshotMessage message) {
        LineClientState.get()
            .applySnapshot(message);
    }

    @Override
    public void handleSaveLineResult(SaveLineResultMessage message) {
        LineClientState.get()
            .applySaveResult(message);
    }

    @Override
    public void handleDeleteLineResult(DeleteLineResultMessage message) {
        LineClientState.get()
            .applyDeleteResult(message);
    }

    @Override
    public void handleBeginCaptureResult(BeginCaptureResultMessage message) {
        LineClientState.get()
            .applyBeginCaptureResult(message);
    }

    @Override
    public void handleCaptureResult(CaptureResultMessage message) {
        LineClientState.get()
            .applyCaptureResult(message);
    }

    @Override
    public void handleLineEditLockState(LineEditLockStateMessage message) {
        LineClientState.get()
            .applyEditLockState(message);
    }

    @Override
    public boolean openRecipePool(String recipeMapId) {
        return NeiNotebookIntegration.openRecipePool(recipeMapId);
    }

    @Override
    public ModularPanel buildNotebookPanel(LineClientState state) {
        return new NotebookPanel(state).build();
    }
}
