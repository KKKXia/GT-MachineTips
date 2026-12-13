package com.kkkxia.gtmachinetips.line.network;

import com.kkkxia.gtmachinetips.notebook.LineClientState;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Drains client line packets and drives edit-lock heartbeats at tick END. */
public final class LineClientTickHandler {

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            LineNetwork.drainClient();
            LineClientState.get()
                .tickEditLock();
        }
    }
}
