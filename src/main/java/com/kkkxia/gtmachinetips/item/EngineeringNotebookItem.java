package com.kkkxia.gtmachinetips.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.factory.PlayerInventoryGuiData;
import com.cleanroommc.modularui.factory.PlayerInventoryGuiFactory;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.kkkxia.gtmachinetips.GTMachineTips;
import com.kkkxia.gtmachinetips.line.network.LineMessages;
import com.kkkxia.gtmachinetips.line.network.LineServerActions;
import com.kkkxia.gtmachinetips.notebook.LineClientState;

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
    public void addInformation(ItemStack itemStack, EntityPlayer player, List<String> tooltips, boolean advanced) {
        tooltips.add(StatCollector.translateToLocal("tooltips.gtmachinetips.engineeringNotebook.tooltips1"));
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) {
            LineClientState state = LineClientState.get();
            if (state.isCapturing()) {
                state.cancelCapture();
            }
            state.onScreenOpened();
        } else if (player instanceof EntityPlayerMP playerMP && LineServerActions.hasCaptureSession(playerMP)) {
            LineServerActions.cancelCapture(playerMP);
            LineServerActions.sendChat(playerMP, LineMessages.CAPTURE_CANCELLED);
            PlayerInventoryGuiFactory.INSTANCE.openFromMainHand(player);
        } else {
            PlayerInventoryGuiFactory.INSTANCE.openFromMainHand(player);
        }
        return stack;
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (!world.isRemote && player instanceof EntityPlayerMP playerMP
            && LineServerActions.hasCaptureSession(playerMP)) {
            return LineServerActions.captureMachine(playerMP, x, y, z);
        }
        return false;
    }

    @Override
    public ModularPanel buildUI(PlayerInventoryGuiData data, PanelSyncManager syncManager, UISettings settings) {
        if (FMLCommonHandler.instance()
            .getEffectiveSide()
            .isClient()) {
            return GTMachineTips.proxy.buildNotebookPanel(LineClientState.get());
        }
        return GTMachineTips.proxy.buildNotebookPanel(LineClientState.empty());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModularScreen createScreen(PlayerInventoryGuiData data, ModularPanel mainPanel) {
        return new GTModularScreen(mainPanel, GTGuiThemes.STANDARD);
    }
}
