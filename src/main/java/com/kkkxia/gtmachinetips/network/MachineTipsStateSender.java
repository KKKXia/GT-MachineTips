package com.kkkxia.gtmachinetips.network;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import com.kkkxia.gtmachinetips.network.packet.S2CMachineTipsState;
import com.kkkxia.gtmachinetips.tip.TipMachine;
import com.kkkxia.gtmachinetips.tip.TipStore;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/**
 * Sends the client side machine tips cache state. The cache only drives the red dot on the cover tab, so it is synced
 * whenever the set of machines with tips can change.
 */
public final class MachineTipsStateSender {

    private MachineTipsStateSender() {}

    public static void send(EntityPlayerMP player) {
        if (player == null) {
            return;
        }
        TipStore store = TipStore.get();
        if (store == null) {
            return;
        }
        List<TipMachine> machines = store.getMachinePositions(player.getCommandSenderName());
        TipNetwork.INSTANCE.sendTo(new S2CMachineTipsState(machines), player);
    }

    public static EntityPlayerMP findOnline(String playerName) {
        if (playerName == null || playerName.isEmpty()) {
            return null;
        }
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return null;
        }
        for (Object entry : server.getConfigurationManager().playerEntityList) {
            if (entry instanceof EntityPlayerMP player && player.getCommandSenderName()
                .equalsIgnoreCase(playerName)) {
                return player;
            }
        }
        return null;
    }

    public static class LoginListener {

        @SubscribeEvent
        public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.player instanceof EntityPlayerMP player) {
                send(player);
            }
        }
    }
}
