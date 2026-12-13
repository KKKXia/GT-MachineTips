package com.kkkxia.gtmachinetips.line.network;

/** Stable message keys shared by the line network and the notebook UI. */
public final class LineMessages {

    public static final String SAVED = "gtmachinetips.msg.line.saved";
    public static final String DELETED = "gtmachinetips.msg.line.deleted";
    public static final String SAVING = "gtmachinetips.msg.line.saving";
    public static final String DELETING = "gtmachinetips.msg.line.deleting";
    public static final String LOADING = "gtmachinetips.msg.line.loading";
    public static final String NAME_EMPTY = "gtmachinetips.msg.line.name_empty";
    public static final String NAME_TOO_LONG = "gtmachinetips.msg.line.name_too_long";
    public static final String DESCRIPTION_TOO_LONG = "gtmachinetips.msg.line.description_too_long";
    public static final String MACHINE_CANVAS_INVALID = "gtmachinetips.msg.line.canvas_invalid";
    public static final String LINKS_TOO_MANY = "gtmachinetips.msg.line.links_too_many";
    public static final String LINK_INVALID = "gtmachinetips.msg.line.link_invalid";
    public static final String LINK_CYCLE = "gtmachinetips.msg.line.link_cycle";
    public static final String EDIT_LOCKED = "gtmachinetips.msg.line.edit_locked";
    public static final String STALE = "gtmachinetips.msg.line.stale";
    public static final String NOT_FOUND = "gtmachinetips.msg.line.not_found";
    public static final String LIMIT = "gtmachinetips.msg.line.limit";
    public static final String INVALID = "gtmachinetips.msg.line.invalid";
    public static final String NOT_HOLDING_NOTEBOOK = "gtmachinetips.msg.line.not_holding_notebook";
    public static final String SERVER_UNAVAILABLE = "gtmachinetips.msg.line.server_unavailable";
    public static final String ERROR = "gtmachinetips.msg.line.error";
    public static final String CAPTURE_STARTED = "gtmachinetips.msg.capture.started";
    public static final String CAPTURE_HINT = "gtmachinetips.msg.capture.hint";
    public static final String CAPTURE_NOT_GT = "gtmachinetips.msg.capture.not_gt";
    public static final String CAPTURE_HATCH = "gtmachinetips.msg.capture.hatch";
    public static final String CAPTURE_DUPLICATE = "gtmachinetips.msg.capture.duplicate";
    public static final String CAPTURE_LINE_MISSING = "gtmachinetips.msg.capture.line_missing";
    public static final String CAPTURE_NO_RECIPE_MAP = "gtmachinetips.msg.capture.no_recipe_map";
    public static final String CAPTURE_NOT_LOADED = "gtmachinetips.msg.capture.not_loaded";
    public static final String CAPTURE_TOO_FAR = "gtmachinetips.msg.capture.too_far";
    public static final String CAPTURE_DONE = "gtmachinetips.msg.capture.done";
    public static final String CAPTURE_CANCELLED = "gtmachinetips.msg.capture.cancelled";
    public static final String RECIPE_ADDED = "gtmachinetips.msg.recipe.added";
    public static final String RECIPE_POOL_UNAVAILABLE = "gtmachinetips.msg.recipe.pool_unavailable";
    public static final String RECIPE_NAME_EMPTY = "gtmachinetips.msg.recipe.name_empty";
    public static final String RECIPE_NAME_TOO_LONG = "gtmachinetips.msg.recipe.name_too_long";
    public static final String RECIPE_RAW_INVALID = "gtmachinetips.msg.recipe.raw_invalid";
    public static final String RECIPE_DURATION_INVALID = "gtmachinetips.msg.recipe.duration_invalid";
    public static final String RECIPE_NOTE_TOO_LONG = "gtmachinetips.msg.recipe.note_too_long";
    public static final String ENERGY_VOLTAGE_INVALID = "gtmachinetips.msg.energy.voltage_invalid";
    public static final String ENERGY_AMPERAGE_INVALID = "gtmachinetips.msg.energy.amperage_invalid";
    public static final String MACHINE_NOT_FOUND = "gtmachinetips.msg.machine.not_found";

    private LineMessages() {}

    public static String keyForCode(String code) {
        if (code == null) return ERROR;
        return switch (code) {
            case "line.name.empty" -> NAME_EMPTY;
            case "line.name.too_long" -> NAME_TOO_LONG;
            case "line.description.too_long" -> DESCRIPTION_TOO_LONG;
            case "line.machine.canvas.invalid" -> MACHINE_CANVAS_INVALID;
            case "line.links.too_many" -> LINKS_TOO_MANY;
            case "line.link.cycle" -> LINK_CYCLE;
            case "line.link.null", "line.link.endpoint.null", "line.link.self", "line.link.machine_missing", "line.link.duplicate" -> LINK_INVALID;
            case "line.edit_locked" -> EDIT_LOCKED;
            case "line.revision.stale" -> STALE;
            case "line.not_found" -> NOT_FOUND;
            case "line.limit.lines" -> LIMIT;
            case "line.null" -> INVALID;
            default -> ERROR;
        };
    }
}
