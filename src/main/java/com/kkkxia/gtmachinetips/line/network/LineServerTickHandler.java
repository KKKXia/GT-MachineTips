package com.kkkxia.gtmachinetips.line.network;

import java.util.UUID;

import com.kkkxia.gtmachinetips.line.lock.LineEditLockManager;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Drains server line packets and expires edit locks at tick END. */
public final class LineServerTickHandler {

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            LineNetwork.drainServer();
            for (UUID lineId : LineEditLockManager.tick(System.currentTimeMillis())) {
                LineNetwork.broadcastLineEditLockState(lineId, null, "");
            }
        }
    }
}
