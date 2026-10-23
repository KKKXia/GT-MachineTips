package com.kkkxia.gtmachinetips;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.kkkxia.gtmachinetips.client.gui.GuiMachineTipsTerminal;
import com.kkkxia.gtmachinetips.container.ContainerMachineTipsTerminal;

import cpw.mods.fml.common.network.IGuiHandler;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

public class TerminalGuiHandler implements IGuiHandler {

    public static final int GUI_ID = 0;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != GUI_ID) {
            return null;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof IGregTechTileEntity)) {
            return null;
        }
        return new ContainerMachineTipsTerminal(player.inventory, tile);
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != GUI_ID) {
            return null;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof IGregTechTileEntity)) {
            return null;
        }
        return new GuiMachineTipsTerminal(player.inventory, tile);
    }
}
