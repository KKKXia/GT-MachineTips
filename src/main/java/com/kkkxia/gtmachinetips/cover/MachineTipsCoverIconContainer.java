package com.kkkxia.gtmachinetips.cover;

import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.interfaces.IIconContainer;

public class MachineTipsCoverIconContainer implements IIconContainer {

    private static final ResourceLocation TEXTURE_FILE = new ResourceLocation(
        "gtmachinetips:textures/items/machine_tips_cover_face.png");

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon() {
        return ItemMachineTipsCover.getFaceIcon();
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getOverlayIcon() {
        return null;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public ResourceLocation getTextureFile() {
        return TEXTURE_FILE;
    }
}
