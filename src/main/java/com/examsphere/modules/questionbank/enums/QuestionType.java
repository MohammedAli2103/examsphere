package com.examsphere.modules.questionbank.enums;

public enum QuestionType {
    MCQ_SINGLE("Single-Choice MCQ", true),
    MCQ_MULTIPLE("Multiple-Choice MCQ", true),
    DESCRIPTIVE("Descriptive", false);

    private final String displayName;
    private final boolean autoGradable;

    QuestionType(String displayName, boolean autoGradable) {
        this.displayName = displayName;
        this.autoGradable = autoGradable;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isAutoGradable() {
        return autoGradable;
    }
}
