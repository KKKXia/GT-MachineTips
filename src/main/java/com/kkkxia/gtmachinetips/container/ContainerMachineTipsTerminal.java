package com.kkkxia.gtmachinetips.container;

import java.util.Arrays;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;

import appeng.container.AEBaseContainer;
import appeng.container.guisync.GuiSync;

@SuppressWarnings("deprecation")
public class ContainerMachineTipsTerminal extends AEBaseContainer {

    private static final String SEPARATOR = "\n";

    @GuiSync(1)
    public String playerList = "";

    private final TileEntity machineTile;

    public ContainerMachineTipsTerminal(InventoryPlayer inventory, TileEntity tile) {
        super(inventory, tile);
        this.machineTile = tile;
        if (!inventory.player.worldObj.isRemote) {
            this.playerList = collectOnlinePlayers();
        }
    }

    public TileEntity getMachineTile() {
        return machineTile;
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
