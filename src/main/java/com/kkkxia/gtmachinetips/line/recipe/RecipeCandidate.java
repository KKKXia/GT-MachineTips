package com.kkkxia.gtmachinetips.line.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.kkkxia.gtmachinetips.line.domain.RecipeCard;
import com.kkkxia.gtmachinetips.line.domain.RecipeProduct;
import com.kkkxia.gtmachinetips.line.domain.VoltageTier;

/** Transport snapshot of a GT/NEI recipe; never keeps handler or GTRecipe references. */
public record RecipeCandidate(String displayName, String recipeMapId, String handlerId, int recipeIndex, long rawEut,
    int durationTicks, int amperage, VoltageTier minVoltageTier, List<ItemStack> itemInputs,
    List<ItemStack> itemOutputs, List<FluidStack> fluidInputs, List<FluidStack> fluidOutputs) {

    public RecipeCandidate {
        Objects.requireNonNull(displayName.trim(), "");
        Objects.requireNonNull(recipeMapId, "");
        Objects.requireNonNull(handlerId, "");
        Objects.requireNonNull(minVoltageTier, "");
        itemInputs = copyItems(itemInputs);
        itemOutputs = copyItems(itemOutputs);
        fluidInputs = copyFluids(fluidInputs);
        fluidOutputs = copyFluids(fluidOutputs);
        if (amperage < 1) {
            amperage = 1;
        }
    }

    /** Converts to the persisted card shape; non-GT candidates are not expected here. */
    public Optional<RecipeCard> toRecipeCard() {
        if (displayName.isEmpty() || rawEut < 0L || durationTicks < 1) {
            return Optional.empty();
        }
        List<RecipeProduct> inputs = products(itemInputs, fluidInputs);
        List<RecipeProduct> outputs = products(itemOutputs, fluidOutputs);
        int primary = outputs.isEmpty() ? -1 : 0;
        return Optional.of(
            new RecipeCard(
                truncate(displayName, 80),
                rawEut,
                durationTicks,
                minVoltageTier,
                buildNote(),
                inputs,
                outputs,
                primary,
                -1,
                handlerId,
                recipeIndex));
    }

    private static List<RecipeProduct> products(List<ItemStack> items, List<FluidStack> fluids) {
        List<RecipeProduct> result = new ArrayList<>();
        for (ItemStack stack : items) {
            if (stack != null) result.add(RecipeProduct.of(stack));
            if (result.size() >= 12) return List.copyOf(result);
        }
        for (FluidStack stack : fluids) {
            if (stack != null) result.add(RecipeProduct.of(stack));
            if (result.size() >= 12) return List.copyOf(result);
        }
        return List.copyOf(result);
    }

    /** Stable identity across NEI categories; NBT is intentionally ignored. */
    public String fingerprint() {
        StringBuilder result = new StringBuilder();
        result.append(recipeMapId)
            .append('|')
            .append(rawEut)
            .append('|')
            .append(durationTicks)
            .append('|')
            .append(amperage);
        for (ItemStack stack : itemInputs) {
            if (stack == null) {
                continue;
            }
            result.append('|')
                .append(Item.itemRegistry.getNameForObject(stack.getItem()))
                .append(':')
                .append(stack.getItemDamage())
                .append('x')
                .append(stack.stackSize);
        }
        for (FluidStack stack : fluidInputs) {
            if (stack == null || stack.getFluid() == null) {
                continue;
            }
            result.append('|')
                .append(
                    stack.getFluid()
                        .getName())
                .append('x')
                .append(stack.amount);
        }
        for (ItemStack stack : itemOutputs) {
            if (stack == null) {
                continue;
            }
            result.append('|')
                .append(Item.itemRegistry.getNameForObject(stack.getItem()))
                .append(':')
                .append(stack.getItemDamage())
                .append('x')
                .append(stack.stackSize);
        }
        for (FluidStack stack : fluidOutputs) {
            if (stack == null || stack.getFluid() == null) {
                continue;
            }
            result.append('|')
                .append(
                    stack.getFluid()
                        .getName())
                .append('x')
                .append(stack.amount);
        }
        return result.toString();
    }

    private String buildNote() {
        StringBuilder note = new StringBuilder("NEI/GT recipe");
        if (!recipeMapId.isEmpty()) {
            note.append(" · ")
                .append(recipeMapId);
        }
        if (amperage > 1) {
            note.append(" · ")
                .append(amperage)
                .append('A');
        }
        return truncate(note.toString(), 500);
    }

    private static List<ItemStack> copyItems(List<ItemStack> source) {
        if (source == null || source.isEmpty()) {
            return List.of();
        }
        List<ItemStack> copy = new ArrayList<>(source.size());
        for (ItemStack stack : source) {
            if (stack != null) {
                copy.add(stack.copy());
            }
        }
        return List.copyOf(copy);
    }

    private static List<FluidStack> copyFluids(List<FluidStack> source) {
        if (source == null || source.isEmpty()) {
            return List.of();
        }
        List<FluidStack> copy = new ArrayList<>(source.size());
        for (FluidStack stack : source) {
            if (stack != null) {
                copy.add(stack.copy());
            }
        }
        return List.copyOf(copy);
    }

    private static String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
