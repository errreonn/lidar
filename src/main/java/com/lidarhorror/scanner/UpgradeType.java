package com.lidarhorror.scanner;

public enum UpgradeType {
    MEMORY("memory"),
    PERCEPTION("perception"),
    SPEED("speed"),
    SIZE("size");

    private final String id;

    UpgradeType(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }
}
