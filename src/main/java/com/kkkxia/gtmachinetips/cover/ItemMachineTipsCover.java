package com.kkkxia.gtmachinetips.cover;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;

import com.kkkxia.gtmachinetips.client.MachineTipsClientCache;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class ItemMachineTipsCover extends Item {

    public static final String NBT_DIM = "dim";
    public static final String NBT_X = "x";
    public static final String NBT_Y = "y";
    public static final String NBT_Z = "z";

    private static final String TEXTURE_NORMAL = "gtmachinetips:machine_tips_cover";
    private static final String TEXTURE_TIPS = "gtmachinetips:machine_tips_cover_tips";
    private static final String TEXTURE_FACE = "gtmachinetips:machine_tips_cover_face";

    @SideOnly(Side.CLIENT)
    private static IIcon iconNormal;
    @SideOnly(Side.CLIENT)
    private static IIcon iconTips;
    @SideOnly(Side.CLIENT)
    private static IIcon iconFace;

    public ItemMachineTipsCover() {
        setUnlocalizedName("gtmachinetips.machineTipsCover");
        setTextureName(TEXTURE_NORMAL);
        setCreativeTab(CreativeTabs.tabTools);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerIcons(IIconRegister register) {
        iconNormal = register.registerIcon(TEXTURE_NORMAL);
        iconTips = register.registerIcon(TEXTURE_TIPS);
        iconFace = register.registerIcon(TEXTURE_FACE);
        this.itemIcon = iconNormal;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIconIndex(ItemStack stack) {
        if (stack == null) {
            return iconNormal;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey(NBT_DIM)) {
            return iconNormal;
        }
        if (MachineTipsClientCache
            .hasTips(tag.getInteger(NBT_DIM), tag.getInteger(NBT_X), tag.getInteger(NBT_Y), tag.getInteger(NBT_Z))) {
            return iconTips;
        }
        return iconNormal;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIconFromDamage(int meta) {
        return iconNormal;
    }

    @SideOnly(Side.CLIENT)
    public static IIcon getFaceIcon() {
        return iconFace;
    }
}
