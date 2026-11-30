package com.kkkxia.gtmachinetips.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.factory.PlayerInventoryGuiData;
import com.cleanroommc.modularui.factory.PlayerInventoryGuiFactory;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.kkkxia.gtmachinetips.notebook.LineClientState;
import com.kkkxia.gtmachinetips.notebook.ui.NotebookPanel;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.modularui2.GTGuiThemes;
import gregtech.api.modularui2.GTModularScreen;

public class EngineeringNotebookItem extends Item implements IGuiHolder<PlayerInventoryGuiData> {

    public EngineeringNotebookItem() {
        setUnlocalizedName("gtmachinetips.engineeringNotebook");
        // Placeholder until the notebook icon is painted; the old terminal texture is reused on purpose.
        setTextureName("gtmachinetips:machine_tips_terminal");
        setCreativeTab(CreativeTabs.tabTools);
        setMaxStackSize(1);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            LineClientState.get()
                .onScreenOpened();
        } else {
            PlayerInventoryGuiFactory.INSTANCE.openFromMainHand(player);
        }
        return stack;
    }

    @Override
    public ModularPanel buildUI(PlayerInventoryGuiData data, PanelSyncManager syncManager, UISettings settings) {
        if (FMLCommonHandler.instance()
            .getEffectiveSide()
            .isClient()) {
            return new NotebookPanel(LineClientState.get()).build();
        }
        return new NotebookPanel(LineClientState.empty()).build();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModularScreen createScreen(PlayerInventoryGuiData data, ModularPanel mainPanel) {
        return new GTModularScreen(mainPanel, GTGuiThemes.STANDARD);
    }
}
