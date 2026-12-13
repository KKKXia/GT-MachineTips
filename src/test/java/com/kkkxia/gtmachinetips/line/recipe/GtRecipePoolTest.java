package com.kkkxia.gtmachinetips.line.recipe;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GtRecipePoolTest {

    @Test
    public void nullInputsReturnEmptyPools() {
        assertTrue(
            GtRecipePool.all(null)
                .isEmpty());
        assertTrue(
            GtRecipePool.forMachine(null)
                .isEmpty());
        assertTrue(
            GtRecipePool.forMachineStack(null)
                .isEmpty());
        assertTrue(
            GtRecipePool.byMapId(null)
                .isEmpty());
        assertTrue(
            GtRecipePool.byMapId("")
                .isEmpty());
    }
}
