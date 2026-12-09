package com.github.adrninistrator.jacgserver.lineage.database;

public final class ProjectAppName {
    public static final String KEY = "CKE_APP_NAME";
    public static final int MAX_LENGTH = 25;

    private ProjectAppName() {
    }

    public static boolean conflicts(String first, String second) {
        return first != null && first.equalsIgnoreCase(second);
    }

    public static boolean isValid(String value) {
        return value != null && value.matches("[A-Za-z][A-Za-z0-9_]{0,24}");
    }
}
