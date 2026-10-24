package com.kkkxia.gtmachinetips.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.kkkxia.gtmachinetips.TerminalGuiScheduler;

import appeng.items.tools.powered.ToolWirelessTerminal;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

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
    @SideOnly(Side.CLIENT)
    public void addCheckedInformation(ItemStack stack, EntityPlayer player, List<String> lines,
        boolean displayMoreInfo) {}
}
