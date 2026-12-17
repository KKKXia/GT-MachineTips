package com.kkkxia.gtmachinetips.line.overclock;

import com.kkkxia.gtmachinetips.line.domain.RecipeProduct;

/** One selected output and its expected amount per second after the node's overclock. */
public record ExpectedProduction(int outputIndex, boolean secondary, RecipeProduct product, double perSecond) {}
