package com.kkkxia.gtmachinetips.line.overclock;

import static org.junit.Assert.assertEquals;

import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.Test;

import com.kkkxia.gtmachinetips.line.domain.EnergySupply;
import com.kkkxia.gtmachinetips.line.domain.MachineEntry;
import com.kkkxia.gtmachinetips.line.domain.MachineHost;
import com.kkkxia.gtmachinetips.line.domain.MachineOverclockProfile;
import com.kkkxia.gtmachinetips.line.domain.RecipeCard;
import com.kkkxia.gtmachinetips.line.domain.RecipeProduct;
import com.kkkxia.gtmachinetips.line.domain.VoltageTier;

public class ProductionRatesTest {

    @Test
    public void supportsMultipleProductsAndKeepsGroupsDisjoint() {
        RecipeProduct first = RecipeProduct.of(new ItemStack(new Item(), 1));
        RecipeProduct second = RecipeProduct.of(new ItemStack(new Item(), 1));
        RecipeProduct third = RecipeProduct.of(new ItemStack(new Item(), 1));
        RecipeCard recipe = new RecipeCard(
            "selection",
            32L,
            20,
            VoltageTier.LV,
            "",
            List.of(),
            List.of(first, second, third),
            List.of(0, 2),
            List.of(1, 2),
            "",
            -1);

        assertEquals(List.of(0, 2), recipe.primaryProductIndices());
        assertEquals(List.of(1), recipe.secondaryProductIndices());
    }

    @Test
    public void appliesOverclockDurationAndOutputChance() {
        RecipeProduct output = RecipeProduct.of(new ItemStack(new Item(), 2), 0.5D);
        RecipeCard recipe = new RecipeCard(
            "rate",
            32L,
            200,
            VoltageTier.LV,
            "",
            List.of(),
            List.of(output),
            List.of(0),
            List.of(),
            "",
            -1);
        MachineEntry machine = MachineEntry.create(
            new MachineHost(0, 0, 0, 0),
            "test",
            "test",
            "",
            recipe,
            new EnergySupply(128L, 1.0D),
            null,
            MachineOverclockProfile.standardMulti(1, 128L, 1),
            0,
            0,
            1L);

        List<ExpectedProduction> rates = ProductionRates.forMachine(machine);

        assertEquals(1, rates.size());
        assertEquals(
            0.2D,
            rates.get(0)
                .perSecond(),
            0.0001D);
    }
}
