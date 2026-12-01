package com.kkkxia.gtmachinetips.line.domain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Server-side invariants for a production line. The codes are stable keys for localized UI/network feedback.
 */
public final class LineValidation {

    public static final int MAX_LINES = 64;
    public static final int MAX_MACHINES_PER_LINE = 128;
    public static final int MAX_LINE_NAME = 64;
    public static final int MAX_DESCRIPTION = 1000;
    public static final int MAX_MACHINE_NAME = 80;
    public static final int MAX_MACHINE_KEY = 256;
    public static final int MAX_RECIPE_MAP_ID = 256;
    public static final int MAX_RECIPE_NAME = 80;
    public static final int MAX_RECIPE_NOTE = 500;
    public static final long MAX_RAW_EUT = 2147483640L;
    public static final int MAX_DURATION_TICKS = 1_000_000;

    private LineValidation() {}

    public static void validateOrThrow(ProductionLine line) {
        List<String> errors = validate(line);
        if (!errors.isEmpty()) {
            throw new LineValidationException(errors.get(0), errors);
        }
    }

    public static List<String> validate(ProductionLine line) {
        List<String> errors = new ArrayList<>();
        if (line == null) {
            errors.add("line.null");
            return errors;
        }

        if (line.name()
            .trim()
            .isEmpty()) {
            errors.add("line.name.empty");
        }
        if (line.name()
            .length() > MAX_LINE_NAME) {
            errors.add("line.name.too_long");
        }
        if (line.description()
            .length() > MAX_DESCRIPTION) {
            errors.add("line.description.too_long");
        }
        if (line.revision() < 1L) {
            errors.add("line.revision.invalid");
        }
        if (line.createdAt() < 0L || line.updatedAt() < 0L) {
            errors.add("line.time.invalid");
        }
        if (line.machineCount() > MAX_MACHINES_PER_LINE) {
            errors.add("line.machines.too_many");
        }

        Set<MachineHost> hosts = new HashSet<>();
        Set<UUID> machineIds = new HashSet<>();
        for (MachineEntry machine : line.machines()) {
            if (machine == null) {
                errors.add("line.machine.null");
                continue;
            }
            if (machine.id() == null) {
                errors.add("line.machine.id.null");
            } else if (!machineIds.add(machine.id())) {
                errors.add("line.machine.duplicate_id");
            }
            if (machine.host() == null) {
                errors.add("line.machine.host.null");
            } else if (!hosts.add(machine.host())) {
                errors.add("line.machine.duplicate_host");
            }
            if (machine.machineName()
                .trim()
                .isEmpty()) {
                errors.add("line.machine.name.empty");
            }
            if (machine.machineName()
                .length() > MAX_MACHINE_NAME) {
                errors.add("line.machine.name.too_long");
            }
            if (machine.machineKey()
                .length() > MAX_MACHINE_KEY) {
                errors.add("line.machine.key.too_long");
            }
            if (machine.recipeMapId()
                .length() > MAX_RECIPE_MAP_ID) {
                errors.add("line.machine.recipe_map.too_long");
            }
            if (machine.createdAt() < 0L || machine.updatedAt() < 0L) {
                errors.add("line.machine.time.invalid");
            }
            if (machine.revision() < 1L) {
                errors.add("line.machine.revision.invalid");
            }
            validateRecipe(machine.recipe(), errors);
        }
        return errors;
    }

    private static void validateRecipe(RecipeCard recipe, List<String> errors) {
        if (recipe == null) {
            errors.add("line.recipe.null");
            return;
        }
        if (recipe.name()
            .trim()
            .isEmpty()) {
            errors.add("line.recipe.name.empty");
        }
        if (recipe.name()
            .length() > MAX_RECIPE_NAME) {
            errors.add("line.recipe.name.too_long");
        }
        if (recipe.rawEut() < 0L || recipe.rawEut() > MAX_RAW_EUT) {
            errors.add("line.recipe.raw_eut.invalid");
        }
        if (recipe.durationTicks() < 1 || recipe.durationTicks() > MAX_DURATION_TICKS) {
            errors.add("line.recipe.duration.invalid");
        }
        if (recipe.minVoltageTier() == null) {
            errors.add("line.recipe.min_tier.null");
        }
        if (recipe.note()
            .length() > MAX_RECIPE_NOTE) {
            errors.add("line.recipe.note.too_long");
        }
    }
}
