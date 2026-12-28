/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.client.scan;

public class ScanControl {
    private boolean previousFullDown;
    private boolean pendingClick;
    private boolean sweeping;
    private boolean previousSphereDown;
    private boolean pendingSphere;
    private boolean sphere;

    public void requestFullScan() {
        this.pendingClick = true;
    }

    public void requestSphereScan() {
        this.pendingSphere = true;
    }

    public boolean isSphere() {
        return this.sphere;
    }

    public boolean update(boolean fullDown, boolean mayStart) {
        return this.update(fullDown, false, mayStart);
    }

    public boolean update(boolean fullDown, boolean sphereDown, boolean mayStart) {
        return this.update(fullDown, sphereDown, mayStart, true, true);
    }

    public boolean update(boolean fullDown, boolean sphereDown, boolean mayStart, boolean allowFull, boolean allowSphere) {
        boolean edge = fullDown && !this.previousFullDown;
        boolean sphereEdge = sphereDown && !this.previousSphereDown;
        this.previousFullDown = fullDown;
        this.previousSphereDown = sphereDown;
        boolean wantSphere = allowSphere && (sphereEdge || this.pendingSphere);
        boolean start = mayStart && !this.sweeping && (allowFull && (edge || this.pendingClick) || wantSphere);
        this.pendingClick = false;
        this.pendingSphere = false;
        if (start) {
            this.sweeping = true;
            this.sphere = wantSphere;
        }
        return start;
    }

    public boolean isSweeping() {
        return this.sweeping;
    }

    public void finish() {
        this.sweeping = false;
    }

    public void cancel() {
        this.sweeping = false;
        this.pendingSphere = false;
        this.pendingClick = false;
    }

    public void reset() {
        this.sphere = false;
        this.sweeping = false;
        this.pendingSphere = false;
        this.pendingClick = false;
        this.previousSphereDown = false;
        this.previousFullDown = false;
    }
}

