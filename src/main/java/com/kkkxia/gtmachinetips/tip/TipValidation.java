package com.kkkxia.gtmachinetips.tip;

public final class TipValidation {

    public static final int MAX_CONTENT_LENGTH = 1000;
    public static final int MAX_RECIPIENT_LENGTH = 32;

    public static final String MSG_SENT = "gtmachinetips.msg.sent";
    public static final String MSG_EMPTY_CONTENT = "gtmachinetips.msg.emptyContent";
    public static final String MSG_CONTENT_TOO_LONG = "gtmachinetips.msg.contentTooLong";
    public static final String MSG_INVALID_RECIPIENT = "gtmachinetips.msg.invalidRecipient";
    public static final String MSG_MACHINE_INVALID = "gtmachinetips.msg.machineInvalid";
    public static final String MSG_INBOX_FULL = "gtmachinetips.msg.inboxFull";
    public static final String MSG_INVALID_TIP = "gtmachinetips.msg.invalidTip";
    public static final String MSG_NO_TERMINAL = "gtmachinetips.msg.noTerminal";
    public static final String MSG_NO_MACHINES = "gtmachinetips.msg.noMachines";

    private TipValidation() {}

    public static String validateContent(String content) {
        if (content == null) {
            return MSG_EMPTY_CONTENT;
        }
        String trimmed = content.trim();
        if (trimmed.isEmpty()) {
            return MSG_EMPTY_CONTENT;
        }
        if (trimmed.length() > MAX_CONTENT_LENGTH) {
            return MSG_CONTENT_TOO_LONG;
        }
        return null;
    }

    public static String validateRecipient(String recipient) {
        if (recipient == null) {
            return MSG_INVALID_RECIPIENT;
        }
        String trimmed = recipient.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_RECIPIENT_LENGTH) {
            return MSG_INVALID_RECIPIENT;
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (Character.isWhitespace(c) || c <= ' ' || c == '\n' || c == '\r' || c == '\t') {
                return MSG_INVALID_RECIPIENT;
            }
        }
        return null;
    }

    public static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
