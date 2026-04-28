package com.cms.Enum;

public enum MessageStatus {
    SENT("Sent"),
    DELIVERED("Delivered"),
    READ("Read");

    private final String displayName;

    MessageStatus(String displayName) {
        this.displayName = displayName;
    }

    // Gets Display Name.
    public String getDisplayName() {
        return displayName;
    }
}
