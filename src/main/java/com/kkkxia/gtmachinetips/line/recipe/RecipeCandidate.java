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
    List<ItemStack> itemOutputs, List<Float> itemOutputChances, List<FluidStack> fluidInputs,
    List<FluidStack> fluidOutputs, List<Float> fluidOutputChances) {

    public RecipeCandidate {
        Objects.requireNonNull(displayName.trim(), "");
        Objects.requireNonNull(recipeMapId, "");
        Objects.requireNonNull(handlerId, "");
        Objects.requireNonNull(minVoltageTier, "");
        itemInputs = copyItems(itemInputs);
        List<ItemStack> rawItemOutputs = itemOutputs;
        List<Float> rawItemOutputChances = itemOutputChances;
        itemOutputs = copyItems(rawItemOutputs);
        itemOutputChances = copyOutputChances(rawItemOutputs, rawItemOutputChances);
        fluidInputs = copyFluids(fluidInputs);
        List<FluidStack> rawFluidOutputs = fluidOutputs;
        List<Float> rawFluidOutputChances = fluidOutputChances;
        fluidOutputs = copyFluids(rawFluidOutputs);
        fluidOutputChances = copyOutputChances(rawFluidOutputs, rawFluidOutputChances);
        if (amperage < 1) {
            amperage = 1;
        }
    }

    public RecipeCandidate(String displayName, String recipeMapId, String handlerId, int recipeIndex, long rawEut,
        int durationTicks, int amperage, VoltageTier minVoltageTier, List<ItemStack> itemInputs,
        List<ItemStack> itemOutputs, List<FluidStack> fluidInputs, List<FluidStack> fluidOutputs) {
        this(
            displayName,
            recipeMapId,
            handlerId,
            recipeIndex,
            rawEut,
            durationTicks,
            amperage,
            minVoltageTier,
            itemInputs,
            itemOutputs,
            List.of(),
            fluidInputs,
            fluidOutputs,
            List.of());
    }

    /** Converts to the persisted card shape; non-GT candidates are not expected here. */
    public Optional<RecipeCard> toRecipeCard() {
        if (displayName.isEmpty() || rawEut < 0L || durationTicks < 1) {
            return Optional.empty();
        }
        List<RecipeProduct> inputs = products(itemInputs, List.of(), fluidInputs, List.of());
        List<RecipeProduct> outputs = products(itemOutputs, itemOutputChances, fluidOutputs, fluidOutputChances);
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

    private static List<RecipeProduct> products(List<ItemStack> items, List<Float> itemChances, List<FluidStack> fluids,
        List<Float> fluidChances) {
        List<RecipeProduct> result = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (stack != null) result.add(RecipeProduct.of(stack, chanceAt(itemChances, i)));
            if (result.size() >= 12) return List.copyOf(result);
        }
        for (int i = 0; i < fluids.size(); i++) {
            FluidStack stack = fluids.get(i);
            if (stack != null) result.add(RecipeProduct.of(stack, chanceAt(fluidChances, i)));
            if (result.size() >= 12) return List.copyOf(result);
        }
        return List.copyOf(result);
    }

    private static double chanceAt(List<Float> chances, int index) {
        if (index < 0 || index >= chances.size() || chances.get(index) == null) return 1.0D;
        return chances.get(index);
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
        for (int i = 0; i < itemOutputs.size(); i++) {
            ItemStack stack = itemOutputs.get(i);
            if (stack == null) {
                continue;
            }
            result.append('|')
                .append(Item.itemRegistry.getNameForObject(stack.getItem()))
                .append(':')
                .append(stack.getItemDamage())
                .append('x')
                .append(stack.stackSize)
                .append('@')
                .append(chanceAt(itemOutputChances, i));
        }
        for (int i = 0; i < fluidOutputs.size(); i++) {
            FluidStack stack = fluidOutputs.get(i);
            if (stack == null || stack.getFluid() == null) {
                continue;
            }
            result.append('|')
                .append(
                    stack.getFluid()
                        .getName())
                .append('x')
                .append(stack.amount)
                .append('@')
                .append(chanceAt(fluidOutputChances, i));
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

    private static <T> List<Float> copyOutputChances(List<T> outputs, List<Float> chances) {
        if (outputs == null || outputs.isEmpty()) return List.of();
        List<Float> copy = new ArrayList<>(outputs.size());
        for (int i = 0; i < outputs.size(); i++) {
            if (outputs.get(i) == null) continue;
            Float chance = chances != null && i < chances.size() ? chances.get(i) : null;
            copy.add(chance == null ? 1.0F : Math.max(0.0F, Math.min(1.0F, chance)));
        }
        return List.copyOf(copy);
    }

    private static String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
