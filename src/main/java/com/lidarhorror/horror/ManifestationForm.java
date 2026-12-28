/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.horror;

public enum ManifestationForm {
    FIGURE,
    CROUCHED,
    CRAWLING,
    CEILING,
    FACE,
    HAND,
    FRACTURE,
    BARRIER,
    LYING,
    LEANING,
    FLOATING,
    FLYING,
    ARMS_SPREAD,
    REACHING,
    HEADLESS,
    HEAD,
    ARMLESS,
    BROKEN,
    GLITCHED,
    BACK_LOOK,
    JOINTS,
    BEACON,
    RING;


    public boolean fullBody() {
        return this != HAND && this != FRACTURE && this != BARRIER && this != LYING && this != HEAD && this != JOINTS && this != BEACON && this != RING && this != CEILING;
    }

    public boolean fixedAnatomy() {
        return this.fullBody() || this == LYING || this == JOINTS || this == CEILING;
    }

    public boolean headOnly() {
        return this == FRACTURE || this == HEAD;
    }

    public boolean hasHead() {
        return this != HAND && this != BARRIER && this != HEADLESS && this != JOINTS && this != BEACON && this != RING;
    }

    public static ManifestationForm byId(int id) {
        return id >= 0 && id < ManifestationForm.values().length ? ManifestationForm.values()[id] : FIGURE;
    }
}

