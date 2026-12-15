package com.kkkxia.gtmachinetips.line.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.jetbrains.annotations.Nullable;

/**
 * Recorded recipe snapshot; not a re-resolvable GTRecipe. Build one from the pool via RecipeCandidate.toRecipeCard().
 */
public record RecipeCard(String name, long rawEut, int durationTicks, VoltageTier minVoltageTier, @Nullable String note,
    List<RecipeProduct> inputs, List<RecipeProduct> outputs, List<Integer> primaryProductIndices,
    List<Integer> secondaryProductIndices, String neiHandlerId, int neiRecipeIndex) {

    public RecipeCard {
        Objects.requireNonNull(name, "");
        note = Objects.toString(note, "");
        Objects.requireNonNull(minVoltageTier, "");
        inputs = copyProducts(inputs);
        outputs = copyProducts(outputs);
        primaryProductIndices = normalizeIndices(primaryProductIndices, outputs.size());
        secondaryProductIndices = normalizeIndices(secondaryProductIndices, outputs.size());
        if (!primaryProductIndices.isEmpty()) {
            List<Integer> filtered = new ArrayList<>(secondaryProductIndices);
            filtered.removeAll(primaryProductIndices);
            secondaryProductIndices = List.copyOf(filtered);
        }
        neiHandlerId = Objects.toString(neiHandlerId, "");
        if (neiRecipeIndex < 0) neiRecipeIndex = -1;
    }

    public RecipeCard(String name, long rawEut, int durationTicks, VoltageTier minVoltageTier, @Nullable String note,
        List<RecipeProduct> inputs, List<RecipeProduct> outputs, int primaryProductIndex, int secondaryProductIndex,
        String neiHandlerId, int neiRecipeIndex) {
        this(
            name,
            rawEut,
            durationTicks,
            minVoltageTier,
            note,
            inputs,
            outputs,
            singleIndex(primaryProductIndex),
            singleIndex(secondaryProductIndex),
            neiHandlerId,
            neiRecipeIndex);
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
            singleIndex(primaryProductIndex),
            singleIndex(secondaryProductIndex),
            "",
            -1);
    }

    public RecipeCard(String name, long rawEut, int durationTicks, VoltageTier minVoltageTier, @Nullable String note) {
        this(name, rawEut, durationTicks, minVoltageTier, note, List.of(), List.of(), List.of(), List.of(), "", -1);
    }

    public static RecipeCard derived(String name, long rawEut, int durationTicks, String note) {
        return new RecipeCard(name, rawEut, durationTicks, VoltageTier.tierForRecipeEut(rawEut), note);
    }

    public List<RecipeProduct> primaryProducts() {
        return productsAt(primaryProductIndices);
    }

    public List<RecipeProduct> secondaryProducts() {
        return productsAt(secondaryProductIndices);
    }

    public boolean isPrimaryProduct(int index) {
        return primaryProductIndices.contains(index);
    }

    public boolean isSecondaryProduct(int index) {
        return secondaryProductIndices.contains(index);
    }

    public RecipeCard withSelection(List<Integer> newPrimaryProductIndices, List<Integer> newSecondaryProductIndices) {
        return new RecipeCard(
            name,
            rawEut,
            durationTicks,
            minVoltageTier,
            note,
            inputs,
            outputs,
            newPrimaryProductIndices,
            newSecondaryProductIndices,
            neiHandlerId,
            neiRecipeIndex);
    }

    public RecipeCard withSelection(int newPrimaryProductIndex, int newSecondaryProductIndex) {
        return withSelection(singleIndex(newPrimaryProductIndex), singleIndex(newSecondaryProductIndex));
    }

    public RecipeCard withProducts(List<RecipeProduct> newInputs, List<RecipeProduct> newOutputs,
        List<Integer> newPrimary, List<Integer> newSecondary) {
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

    public RecipeCard withProducts(List<RecipeProduct> newInputs, List<RecipeProduct> newOutputs, int newPrimary,
        int newSecondary) {
        return withProducts(newInputs, newOutputs, singleIndex(newPrimary), singleIndex(newSecondary));
    }

    private List<RecipeProduct> productsAt(List<Integer> indices) {
        if (indices.isEmpty()) return List.of();
        List<RecipeProduct> result = new ArrayList<>(indices.size());
        for (int index : indices) {
            if (index >= 0 && index < outputs.size()) result.add(outputs.get(index));
        }
        return List.copyOf(result);
    }

    private static List<Integer> singleIndex(int index) {
        return index >= 0 ? List.of(index) : List.of();
    }

    private static List<Integer> normalizeIndices(List<Integer> source, int size) {
        if (source == null || source.isEmpty()) return List.of();
        List<Integer> result = new ArrayList<>();
        for (Integer index : source) {
            if (index != null && index >= 0 && index < size && !result.contains(index)) {
                result.add(index);
            }
        }
        Collections.sort(result);
        return List.copyOf(result);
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
}
