package com.examsphere.modules.examsecurity.enums;

/**
 * Security signals observed during an active examination attempt.
 * Note: Network interruptions are non-punitive (default weight 0) and preserved for recovery.
 */
public enum SecurityEventType {
    TAB_SWITCH(SeverityLevel.MEDIUM, 2),
    FOCUS_LOSS(SeverityLevel.LOW, 1),
    FULLSCREEN_EXIT(SeverityLevel.MEDIUM, 2),
    COPY_ATTEMPT(SeverityLevel.MEDIUM, 2),
    PASTE_ATTEMPT(SeverityLevel.HIGH, 3),
    DEVTOOLS_SIGNAL(SeverityLevel.HIGH, 3),
    DUPLICATE_EXAM_SESSION(SeverityLevel.HIGH, 3),
    CONCURRENT_LOGIN(SeverityLevel.MEDIUM, 2),
    RAPID_ANSWERING(SeverityLevel.MEDIUM, 2),
    IP_ADDRESS_CHANGED(SeverityLevel.LOW, 1),
    NETWORK_INTERRUPTION(SeverityLevel.INFO, 0),
    HEARTBEAT_RESTORED(SeverityLevel.INFO, 0),
    HEARTBEAT(SeverityLevel.INFO, 0);

    private final SeverityLevel severity;
    private final int defaultWeight;

    SecurityEventType(SeverityLevel severity, int defaultWeight) {
        this.severity = severity;
        this.defaultWeight = defaultWeight;
    }

    public SeverityLevel getSeverity() {
        return severity;
    }

    public int getDefaultWeight() {
        return defaultWeight;
    }
}
