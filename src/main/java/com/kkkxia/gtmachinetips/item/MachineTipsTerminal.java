package com.kkkxia.gtmachinetips.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.kkkxia.gtmachinetips.TerminalGuiScheduler;
import com.kkkxia.gtmachinetips.tip.TerminalSelection;
import com.kkkxia.gtmachinetips.tip.TipMachine;

import appeng.items.tools.powered.ToolWirelessTerminal;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

public class MachineTipsTerminal extends ToolWirelessTerminal {

    public MachineTipsTerminal() {
        super();
        setUnlocalizedName("gtmachinetips.machineTipsTerminal");
        setTextureName("gtmachinetips:machine_tips_terminal");
        setCreativeTab(CreativeTabs.tabTools);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack itemStack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            TerminalGuiScheduler.schedule(player, world, (int) player.posX, (int) player.posY, (int) player.posZ);
        }
        return itemStack;
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            return false;
        }
        return toggleSelectedMachine(stack, player, world, x, y, z);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            return false;
        }
        return toggleSelectedMachine(stack, player, world, x, y, z);
    }

    private boolean toggleSelectedMachine(ItemStack stack, EntityPlayer player, World world, int x, int y, int z) {
        if (!TerminalSelection.isSelecting(stack)) {
            return false;
        }

        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof IGregTechTileEntity machineTile)) {
            return false;
        }

        IMetaTileEntity mte = machineTile.getMetaTileEntity();
        if (mte == null) {
            return false;
        }

        TipMachine machine = new TipMachine(
            world.provider.dimensionId,
            x,
            y,
            z,
            mte.getLocalNameKey(),
            mte.getLocalName());
        TerminalSelection.ToggleResult result = TerminalSelection.toggleMachine(stack, machine);

        String display = mte.getLocalName();
        if (display == null || display.isEmpty()) {
            display = mte.getMetaName();
        }
        if (display == null || display.isEmpty()) {
            display = StatCollector.translateToLocal("gui.gtmachinetips.unknownMachine");
        }

        switch (result) {
            case ADDED -> player
                .addChatMessage(new ChatComponentTranslation("gtmachinetips.msg.machineAdded", display));
            case REMOVED -> player
                .addChatMessage(new ChatComponentTranslation("gtmachinetips.msg.machineRemoved", display));
            case FULL -> player.addChatMessage(
                new ChatComponentTranslation("gtmachinetips.msg.machinesFull", TipMachine.MAX_MACHINES));
        }

        player.inventory.markDirty();
        if (player instanceof EntityPlayerMP playerMP && playerMP.inventoryContainer != null) {
            playerMP.inventoryContainer.detectAndSendChanges();
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addCheckedInformation(ItemStack stack, EntityPlayer player, List<String> lines,
        boolean displayMoreInfo) {}
}
