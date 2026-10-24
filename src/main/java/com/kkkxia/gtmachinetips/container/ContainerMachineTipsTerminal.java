package com.kkkxia.gtmachinetips.container;

import java.util.Arrays;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;

import com.kkkxia.gtmachinetips.tip.TerminalSelection;

import appeng.container.AEBaseContainer;
import appeng.container.guisync.GuiSync;

@SuppressWarnings("deprecation")
public class ContainerMachineTipsTerminal extends AEBaseContainer {

    private static final String SEPARATOR = "\n";

    @GuiSync(1)
    public String playerList = "";

    @GuiSync(2)
    public boolean selecting;

    @GuiSync(3)
    public String machinesBlob = "";

    public ContainerMachineTipsTerminal(InventoryPlayer inventory) {
        super(inventory, new TerminalGuiItem(inventory.player.getHeldItem(), inventory.currentItem));
        if (!inventory.player.worldObj.isRemote) {
            this.playerList = collectOnlinePlayers();
        }
    }

    @Override
    public void detectAndSendChanges() {
        if (this.getInventoryPlayer().player instanceof EntityPlayerMP) {
            ItemStack held = this.getInventoryPlayer().player.getHeldItem();
            boolean heldSelecting = TerminalSelection.isSelecting(held);
            String blob = TerminalSelection.encode(held);

            if (this.selecting != heldSelecting) {
                this.selecting = heldSelecting;
            }
            if (!blob.equals(this.machinesBlob)) {
                this.machinesBlob = blob;
            }
        }

        super.detectAndSendChanges();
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
