package com.kkkxia.gtmachinetips.line.recipe;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import com.kkkxia.gtmachinetips.line.domain.RecipeCard;
import com.kkkxia.gtmachinetips.line.domain.VoltageTier;

public class RecipeCandidateTest {

    @Test
    public void clampsProductSelectionWithoutProducts() {
        RecipeCard card = new RecipeCard("test", 32L, 20, VoltageTier.LV, "", List.of(), List.of(), 4, 9);
        assertTrue(
            card.primaryProductIndices()
                .isEmpty());
        assertTrue(
            card.secondaryProductIndices()
                .isEmpty());
    }

    @Test
    public void convertsGtCandidateToRecipeCard() {
        RecipeCandidate candidate = candidate("铂粉离心", "gt.recipe.centrifuge", 480L, 60, 1, VoltageTier.HV);

        RecipeCard card = candidate.toRecipeCard()
            .orElseThrow(AssertionError::new);

        assertEquals("铂粉离心", card.name());
        assertEquals(480L, card.rawEut());
        assertEquals(60, card.durationTicks());
        assertEquals(VoltageTier.HV, card.minVoltageTier());
        assertEquals("", card.neiHandlerId());
        assertEquals(0, card.neiRecipeIndex());
        assertTrue(
            card.note()
                .contains("gt.recipe.centrifuge"));
    }

    @Test
    public void truncatesLongDisplayNames() {
        StringBuilder longName = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            longName.append('x');
        }
        RecipeCandidate candidate = new RecipeCandidate(
            longName.toString(),
            "gt.recipe.test",
            "",
            0,
            32L,
            20,
            1,
            VoltageTier.LV,
            List.of(),
            List.of(),
            List.of(),
            List.of());

        assertEquals(
            80,
            candidate.toRecipeCard()
                .orElseThrow(AssertionError::new)
                .name()
                .length());
    }

    @Test
    public void rejectsCandidatesWithoutUsableNumbers() {
        assertFalse(
            candidate("bad", "gt.recipe.test", 32L, 0, 1, VoltageTier.LV).toRecipeCard()
                .isPresent());
        assertFalse(
            candidate("bad", "gt.recipe.test", -1L, 20, 1, VoltageTier.LV).toRecipeCard()
                .isPresent());
    }

    @Test
    public void normalizesAmperageAndFingerprint() {
        RecipeCandidate candidate = candidate("test", "gt.recipe.test", 90L, 20, 0, VoltageTier.LV);
        assertEquals(1, candidate.amperage());

        RecipeCandidate same = candidate("test", "gt.recipe.test", 90L, 20, 1, VoltageTier.LV);
        RecipeCandidate other = candidate("test", "gt.recipe.other", 90L, 20, 1, VoltageTier.LV);
        assertEquals(candidate.fingerprint(), same.fingerprint());
        assertNotEquals(candidate.fingerprint(), other.fingerprint());
    }

    private static RecipeCandidate candidate(String displayName, String recipeMapId, long rawEut, int durationTicks,
        int amperage, VoltageTier tier) {
        return new RecipeCandidate(
            displayName,
            recipeMapId,
            "",
            0,
            rawEut,
            durationTicks,
            amperage,
            tier,
            List.of(),
            List.of(),
            List.of(),
            List.of());
    }
}
