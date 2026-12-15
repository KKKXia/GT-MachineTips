package com.kkkxia.gtmachinetips.line.domain;

import java.util.Objects;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.Nullable;

/** One item or fluid output; stacks are snapshots, never live recipe references. */
public record RecipeProduct(@Nullable ItemStack item, @Nullable FluidStack fluid, double chance) {

    public RecipeProduct {
        if ((item == null) == (fluid == null)) {
            throw new IllegalArgumentException("exactly one of item/fluid is required");
        }
        item = item == null ? null : item.copy();
        fluid = fluid == null ? null : fluid.copy();
        if (!Double.isFinite(chance)) chance = 1.0D;
        chance = Math.max(0.0D, Math.min(1.0D, chance));
    }

    public RecipeProduct(ItemStack item, FluidStack fluid) {
        this(item, fluid, 1.0D);
    }

    public static RecipeProduct of(ItemStack stack) {
        return of(stack, 1.0D);
    }

    public static RecipeProduct of(ItemStack stack, double chance) {
        return new RecipeProduct(Objects.requireNonNull(stack, "stack"), null, chance);
    }

    public static RecipeProduct of(FluidStack stack) {
        return of(stack, 1.0D);
    }

    public static RecipeProduct of(FluidStack stack, double chance) {
        return new RecipeProduct(null, Objects.requireNonNull(stack, "stack"), chance);
    }

    public int amount() {
        if (item != null) return item.stackSize;
        return fluid == null ? 0 : fluid.amount;
    }

    public double expectedAmount() {
        return amount() * chance;
    }

    public boolean isItem() {
        return item != null;
    }

    public boolean isFluid() {
        return fluid != null;
    }

    public String displayName() {
        if (item != null) return item.getDisplayName();
        if (fluid != null) return fluid.getLocalizedName();
        return "";
    }

    public NBTTagCompound writeToNbt() {
        NBTTagCompound tag = new NBTTagCompound();
        if (item != null) {
            NBTTagCompound itemTag = new NBTTagCompound();
            item.writeToNBT(itemTag);
            tag.setTag("item", itemTag);
        } else {
            NBTTagCompound fluidTag = new NBTTagCompound();
            fluid.writeToNBT(fluidTag);
            tag.setTag("fluid", fluidTag);
        }
        if (chance < 1.0D) tag.setFloat("chance", (float) chance);
        return tag;
    }

    public static @Nullable RecipeProduct readFromNbt(NBTTagCompound tag) {
        if (tag == null || tag.hasNoTags()) return null;
        double chance = tag.hasKey("chance") ? tag.getFloat("chance") : 1.0D;
        if (tag.hasKey("item", 10)) {
            ItemStack stack = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("item"));
            return stack == null ? null : of(stack, chance);
        }
        if (tag.hasKey("fluid", 10)) {
            FluidStack stack = FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("fluid"));
            return stack == null ? null : of(stack, chance);
        }
        return null;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RecipeProduct product)) return false;
        if (Double.compare(chance, product.chance) != 0) return false;
        if (item != null) {
            return product.item != null && ItemStack.areItemStacksEqual(item, product.item);
        }
        return fluid != null && product.fluid != null
            && fluid.isFluidEqual(product.fluid)
            && fluid.amount == product.fluid.amount;
    }

    @Override
    public int hashCode() {
        int result = Double.hashCode(chance);
        if (item != null) {
            return 31 * result + 31 * Item.getIdFromItem(item.getItem()) + item.getItemDamage();
        }
        if (fluid != null && fluid.getFluid() != null) {
            return 31 * result + fluid.getFluid()
                .getID() + fluid.amount;
        }
        return result;
    }
}
