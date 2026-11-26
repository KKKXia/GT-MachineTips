package com.kkkxia.gtmachinetips.cover;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import gregtech.api.covers.CoverContext;
import gregtech.api.interfaces.ITexture;
import gregtech.common.covers.Cover;

public class CoverMachineTips extends Cover {

    public CoverMachineTips(CoverContext context, ITexture texture) {
        super(context, texture);
    }

    // The machine notebook panel returns with the new store; until then the cover is a decorative marker.

    /**
     * Attaches the covered machine position to the item stack so the future cover tab can resolve its machine.
     */
    @Override
    public ItemStack asItemStack() {
        ItemStack stack = super.asItemStack();
        if (stack == null) {
            return null;
        }
        if (getTile() instanceof TileEntity tile && tile.getWorldObj() != null) {
            NBTTagCompound tag = stack.getTagCompound();
            if (tag == null) {
                tag = new NBTTagCompound();
                stack.setTagCompound(tag);
            }
            tag.setInteger(ItemMachineTipsCover.NBT_DIM, tile.getWorldObj().provider.dimensionId);
            tag.setInteger(ItemMachineTipsCover.NBT_X, tile.xCoord);
            tag.setInteger(ItemMachineTipsCover.NBT_Y, tile.yCoord);
            tag.setInteger(ItemMachineTipsCover.NBT_Z, tile.zCoord);
        }
        return stack;
    }
}
