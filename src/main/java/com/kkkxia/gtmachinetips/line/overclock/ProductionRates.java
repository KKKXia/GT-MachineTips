package com.kkkxia.gtmachinetips.line.overclock;

import java.util.ArrayList;
import java.util.List;

import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.RecipeCard;
import com.kkkxia.gtmachinetips.line.domain.RecipeProduct;

/** Expected selected-output rates from a recipe after applying the node's standard overclock. */
public final class ProductionRates {

    private ProductionRates() {}

    public static List<ExpectedProduction> forMachine(MachineEntry machine) {
        OverclockResult overclock = OverclockMath.calculate(machine);
        if (overclock.status() != OverclockResult.Status.OK || overclock.calculatedDuration() < 1) {
            return List.of();
        }
        RecipeCard recipe = machine.recipe();
        if (recipe.outputs()
            .isEmpty()) {
            return List.of();
        }
        double craftsPerSecond = 20.0D / overclock.calculatedDuration();
        List<ExpectedProduction> result = new ArrayList<>();
        addSelected(result, recipe, recipe.primaryProductIndices(), false, craftsPerSecond);
        addSelected(result, recipe, recipe.secondaryProductIndices(), true, craftsPerSecond);
        return List.copyOf(result);
    }

    private static void addSelected(List<ExpectedProduction> result, RecipeCard recipe, List<Integer> indices,
        boolean secondary, double craftsPerSecond) {
        for (int index : indices) {
            if (index < 0 || index >= recipe.outputs()
                .size()) {
                continue;
            }
            RecipeProduct product = recipe.outputs()
                .get(index);
            result.add(new ExpectedProduction(index, secondary, product, product.expectedAmount() * craftsPerSecond));
        }
    }
}
