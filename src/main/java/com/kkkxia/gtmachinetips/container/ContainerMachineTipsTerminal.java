package com.kkkxia.gtmachinetips.container;

import java.util.Arrays;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.server.MinecraftServer;

import appeng.container.AEBaseContainer;
import appeng.container.guisync.GuiSync;

@SuppressWarnings("deprecation")
public class ContainerMachineTipsTerminal extends AEBaseContainer {

    private static final String SEPARATOR = "\n";

    @GuiSync(1)
    public String playerList = "";

    public ContainerMachineTipsTerminal(InventoryPlayer inventory) {
        super(inventory, new TerminalGuiItem(inventory.player.getHeldItem(), inventory.currentItem));
        if (!inventory.player.worldObj.isRemote) {
            this.playerList = collectOnlinePlayers();
        }
    }

    private static String collectOnlinePlayers() {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return "";
        }

        String[] names = server.getAllUsernames();
        Arrays.sort(names);

        StringBuilder builder = new StringBuilder();
        for (String name : names) {
            if (builder.length() > 0) {
                builder.append(SEPARATOR);
            }
            builder.append(name);
        }
        return builder.toString();
    }
}
