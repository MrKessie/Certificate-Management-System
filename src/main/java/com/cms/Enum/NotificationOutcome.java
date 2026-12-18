package com.cms.Enum;

public enum NotificationOutcome {
    /** Handed to the mail server or SMS gateway. */
    SENT,
    /** The mail server or SMS gateway refused it. */
    FAILED,
    /** Not sent: the student has no address or number, or the channel is not set up. */
    SKIPPED
}
