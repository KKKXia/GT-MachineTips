package com.kkkxia.gtmachinetips.line.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.jetbrains.annotations.Nullable;

/**
 * Recorded recipe snapshot; not a re-resolvable GTRecipe. Build one from the pool via RecipeCandidate.toRecipeCard().
 */
public record RecipeCard(String name, long rawEut, int durationTicks, VoltageTier minVoltageTier, @Nullable String note,
    List<RecipeProduct> inputs, List<RecipeProduct> outputs, int primaryProductIndex, int secondaryProductIndex,
    String neiHandlerId, int neiRecipeIndex) {

    public RecipeCard {
        Objects.requireNonNull(name, "");
        note = Objects.toString(note, "");
        Objects.requireNonNull(minVoltageTier, "");
        inputs = copyProducts(inputs);
        outputs = copyProducts(outputs);
        primaryProductIndex = normalizeIndex(primaryProductIndex, outputs.size());
        secondaryProductIndex = normalizeIndex(secondaryProductIndex, outputs.size());
        if (primaryProductIndex >= 0 && primaryProductIndex == secondaryProductIndex) {
            secondaryProductIndex = -1;
        }
        neiHandlerId = Objects.toString(neiHandlerId, "");
        if (neiRecipeIndex < 0) neiRecipeIndex = -1;
    }

    public RecipeCard(String name, long rawEut, int durationTicks, VoltageTier minVoltageTier, @Nullable String note,
        List<RecipeProduct> inputs, List<RecipeProduct> outputs, int primaryProductIndex, int secondaryProductIndex) {
        this(
            name,
            rawEut,
            durationTicks,
            minVoltageTier,
            note,
            inputs,
            outputs,
            primaryProductIndex,
            secondaryProductIndex,
            "",
            -1);
    }

    public RecipeCard(String name, long rawEut, int durationTicks, VoltageTier minVoltageTier, @Nullable String note) {
        this(name, rawEut, durationTicks, minVoltageTier, note, List.of(), List.of(), -1, -1, "", -1);
    }

    public static RecipeCard derived(String name, long rawEut, int durationTicks, String note) {
        return new RecipeCard(name, rawEut, durationTicks, VoltageTier.tierForRecipeEut(rawEut), note);
    }

    public @Nullable RecipeProduct primaryProduct() {
        return primaryProductIndex >= 0 && primaryProductIndex < outputs.size() ? outputs.get(primaryProductIndex)
            : null;
    }

    public @Nullable RecipeProduct secondaryProduct() {
        return secondaryProductIndex >= 0 && secondaryProductIndex < outputs.size() ? outputs.get(secondaryProductIndex)
            : null;
    }

    public RecipeCard withSelection(int newPrimaryProductIndex, int newSecondaryProductIndex) {
        return new RecipeCard(
            name,
            rawEut,
            durationTicks,
            minVoltageTier,
            note,
            inputs,
            outputs,
            newPrimaryProductIndex,
            newSecondaryProductIndex,
            neiHandlerId,
            neiRecipeIndex);
    }

    public RecipeCard withProducts(List<RecipeProduct> newInputs, List<RecipeProduct> newOutputs, int newPrimary,
        int newSecondary) {
        return new RecipeCard(
            name,
            rawEut,
            durationTicks,
            minVoltageTier,
            note,
            newInputs,
            newOutputs,
            newPrimary,
            newSecondary,
            neiHandlerId,
            neiRecipeIndex);
    }

    private static List<RecipeProduct> copyProducts(List<RecipeProduct> source) {
        if (source == null || source.isEmpty()) return List.of();
        List<RecipeProduct> result = new ArrayList<>(source.size());
        for (RecipeProduct product : source) {
            if (product != null) result.add(product);
            if (result.size() >= 32) break;
        }
        return List.copyOf(result);
    }

    private static int normalizeIndex(int index, int size) {
        return index >= 0 && index < size ? index : -1;
    }
}
