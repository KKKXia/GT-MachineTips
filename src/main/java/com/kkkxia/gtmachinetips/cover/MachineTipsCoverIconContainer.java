package com.kkkxia.gtmachinetips.cover;

import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.IIconContainer;

public class MachineTipsCoverIconContainer implements IIconContainer, Runnable {

    public static final String ICON_NAME = "gtmachinetips:machine_tips_cover_face";

    @SideOnly(Side.CLIENT)
    private static IIcon icon;

    public MachineTipsCoverIconContainer() {
        GregTechAPI.sGTBlockIconload.add(this);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void run() {
        icon = GregTechAPI.sBlockIcons.registerIcon(ICON_NAME);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon() {
        return icon;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getOverlayIcon() {
        return null;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public ResourceLocation getTextureFile() {
        return TextureMap.locationBlocksTexture;
    }
}
