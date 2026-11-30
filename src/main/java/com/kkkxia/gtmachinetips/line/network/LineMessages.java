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
    public static final String STALE = "gtmachinetips.msg.line.stale";
    public static final String NOT_FOUND = "gtmachinetips.msg.line.not_found";
    public static final String LIMIT = "gtmachinetips.msg.line.limit";
    public static final String INVALID = "gtmachinetips.msg.line.invalid";
    public static final String NOT_HOLDING_NOTEBOOK = "gtmachinetips.msg.line.not_holding_notebook";
    public static final String SERVER_UNAVAILABLE = "gtmachinetips.msg.line.server_unavailable";
    public static final String ERROR = "gtmachinetips.msg.line.error";

    private LineMessages() {}

    public static String keyForCode(String code) {
        if (code == null) return ERROR;
        return switch (code) {
            case "line.name.empty" -> NAME_EMPTY;
            case "line.name.too_long" -> NAME_TOO_LONG;
            case "line.description.too_long" -> DESCRIPTION_TOO_LONG;
            case "line.revision.stale" -> STALE;
            case "line.not_found" -> NOT_FOUND;
            case "line.limit.lines" -> LIMIT;
            case "line.null" -> INVALID;
            default -> ERROR;
        };
    }
}
