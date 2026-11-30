package com.kkkxia.gtmachinetips;

import com.kkkxia.gtmachinetips.line.network.DeleteLineResultMessage;
import com.kkkxia.gtmachinetips.line.network.LineClientTickHandler;
import com.kkkxia.gtmachinetips.line.network.LinesSnapshotMessage;
import com.kkkxia.gtmachinetips.line.network.SaveLineResultMessage;
import com.kkkxia.gtmachinetips.notebook.LineClientState;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        FMLCommonHandler.instance()
            .bus()
            .register(new LineClientTickHandler());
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
}
