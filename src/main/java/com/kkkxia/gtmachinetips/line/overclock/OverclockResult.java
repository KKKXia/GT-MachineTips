package com.kkkxia.gtmachinetips.line.overclock;

/** Result of a standard overclock calculation; unsupported cases never pretend to have a result. */
public record OverclockResult(Status status, int overclocks, long calculatedEut, int calculatedDuration,
    long effectivePower, boolean clippedVoltage, boolean clippedAmperage, boolean fractionalAmperage) {

    public enum Status {
        OK,
        INSUFFICIENT_POWER,
        INVALID_RECIPE,
        UNSUPPORTED,
        UNKNOWN_PROFILE
    }

    public static OverclockResult unsupported() {
        return new OverclockResult(Status.UNSUPPORTED, 0, 0L, 0, 0L, false, false, false);
    }

    public static OverclockResult unknownProfile() {
        return new OverclockResult(Status.UNKNOWN_PROFILE, 0, 0L, 0, 0L, false, false, false);
    }

    public static OverclockResult invalidRecipe() {
        return new OverclockResult(Status.INVALID_RECIPE, 0, 0L, 0, 0L, false, false, false);
    }

    public boolean hasResult() {
        return status == Status.OK;
    }
}
