package com.kkkxia.gtmachinetips;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class TerminalGuiScheduler {

    private static final List<Request> PENDING = new ArrayList<>();

    public static void schedule(EntityPlayer player, World world, int x, int y, int z) {
        PENDING.add(new Request(player, world, x, y, z));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) {
            return;
        }

        for (int i = 0; i < PENDING.size(); i++) {
            Request request = PENDING.get(i);
            EntityPlayer player = request.player;
            if (player instanceof EntityPlayerMP playerMP && playerMP.playerNetServerHandler != null) {
                player.openGui(
                    GTMachineTips.instance,
                    TerminalGuiHandler.GUI_ID,
                    request.world,
                    request.x,
                    request.y,
                    request.z);
            }
        }
        PENDING.clear();
    }

    private static final class Request {

        private final EntityPlayer player;
        private final World world;
        private final int x;
        private final int y;
        private final int z;

        private Request(EntityPlayer player, World world, int x, int y, int z) {
            this.player = player;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }
}
