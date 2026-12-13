package com.kkkxia.gtmachinetips.line.lock;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import com.kkkxia.gtmachinetips.line.network.LineNetwork;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/** Releases all edit locks owned by a player who leaves the server. */
public final class LineEditLockEvents {

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.player instanceof EntityPlayerMP player)) return;
        UUID playerId = player.getUniqueID();
        LineNetwork.enqueueServer(() -> {
            for (UUID lineId : LineEditLockManager.releasePlayer(playerId)) {
                LineNetwork.broadcastLineEditLockState(lineId, null, "");
            }
        });
    }
}
