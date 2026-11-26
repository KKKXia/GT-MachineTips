package com.kkkxia.gtmachinetips.cover;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class ItemMachineTipsCover extends Item {

    public static final String NBT_DIM = "dim";
    public static final String NBT_X = "x";
    public static final String NBT_Y = "y";
    public static final String NBT_Z = "z";

    private static final String TEXTURE_NORMAL = "gtmachinetips:machine_tips_cover";
    private static final String TEXTURE_ATTENTION = "gtmachinetips:machine_tips_cover_tips";

    @SideOnly(Side.CLIENT)
    private static IIcon iconNormal;
    @SideOnly(Side.CLIENT)
    private static IIcon iconAttention;

    public ItemMachineTipsCover() {
        setUnlocalizedName("gtmachinetips.machineTipsCover");
        setTextureName(TEXTURE_NORMAL);
        setCreativeTab(CreativeTabs.tabTools);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerIcons(IIconRegister register) {
        iconNormal = register.registerIcon(TEXTURE_NORMAL);
        // Kept registered for the restored cover tab; the item currently always uses the plain icon.
        iconAttention = register.registerIcon(TEXTURE_ATTENTION);
        this.itemIcon = iconNormal;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIconIndex(ItemStack stack) {
        return iconNormal;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIconFromDamage(int meta) {
        return iconNormal;
    }
}
