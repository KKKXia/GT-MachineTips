package com.kkkxia.gtmachinetips;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

public class TerminalInteractionHandler {

    @SubscribeEvent
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || event.world.isRemote) {
            return;
        }

        EntityPlayer player = event.entityPlayer;
        ItemStack held = player.getHeldItem();
        if (held == null || held.getItem() != CommonProxy.machineTipsTerminal) {
            return;
        }

        TileEntity tile = event.world.getTileEntity(event.x, event.y, event.z);
        if (!(tile instanceof IGregTechTileEntity gtTile) || gtTile.getMetaTileEntity() == null) {
            return;
        }

        event.setCanceled(true);
        player.openGui(GTMachineTips.instance, TerminalGuiHandler.GUI_ID, event.world, event.x, event.y, event.z);
    }
}
