package com.kkkxia.gtmachinetips.line.domain;

import java.util.Objects;

import org.jetbrains.annotations.Nullable;

/**
 * Recorded recipe snapshot; not a re-resolvable GTRecipe. Build one from the pool via RecipeCandidate.toRecipeCard().
 */
public record RecipeCard(String name, long rawEut, int durationTicks, VoltageTier minVoltageTier,
    @Nullable String note) {

    public RecipeCard {
        Objects.requireNonNull(name, "");
        note = Objects.toString(note, "");
        Objects.requireNonNull(minVoltageTier, "");
    }

    public static RecipeCard derived(String name, long rawEut, int durationTicks, String note) {
        return new RecipeCard(name, rawEut, durationTicks, VoltageTier.tierForRecipeEut(rawEut), note);
    }
}
