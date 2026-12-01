package com.kkkxia.gtmachinetips.line.network;

import com.kkkxia.gtmachinetips.notebook.LineClientState;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;

/** Clears client-side line and edit-lock state when leaving a server. */
public final class LineClientDisconnectHandler {

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        LineNetwork.enqueueClient(
            () -> LineClientState.get()
                .onDisconnected());
    }
}
