package com.examsphere.modules.user.enums;

public enum Role {
    ADMIN("Administrator"),
    FACULTY("Faculty"),
    STUDENT("Student");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getAuthority() {
        return "ROLE_" + name();
    }
}
