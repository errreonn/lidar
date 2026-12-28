/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.story;

import java.util.Random;

public class BossPhases {
    private final int[] order = new int[]{0, 1, 2, 3};
    private float health;
    private int broken;

    public BossPhases(long seed, float health, int broken) {
        Random random = new Random(seed);
        for (int i = 3; i > 0; --i) {
            int j = random.nextInt(i + 1);
            int v = this.order[i];
            this.order[i] = this.order[j];
            this.order[j] = v;
        }
        this.broken = broken & 0xF;
        this.health = Math.max(0.0f, Math.min(3000.0f, health));
        if (this.phase() < 4) {
            this.health = Math.max(this.floor(), this.health);
        }
    }

    public int phase() {
        return Integer.bitCount(this.broken);
    }

    public float floor() {
        return 3000.0f * (float)(4 - this.phase()) / 5.0f;
    }

    public float health() {
        return this.health;
    }

    public int broken() {
        return this.broken;
    }

    public boolean locked() {
        return this.phase() < 4 && this.health <= this.floor() + 0.001f;
    }

    public int activeWard() {
        if (!this.locked()) {
            return -1;
        }
        for (int i : this.order) {
            if ((this.broken & 1 << i) != 0) continue;
            return i;
        }
        return -1;
    }

    public float scan(float damage) {
        if (!Float.isFinite(damage) || damage <= 0.0f || this.locked()) {
            return 0.0f;
        }
        float before = this.health;
        this.health = Math.max(this.floor(), this.health - damage);
        return before - this.health;
    }

    public boolean breakWard(int ward) {
        if (ward < 0 || ward != this.activeWard()) {
            return false;
        }
        this.broken |= 1 << ward;
        return true;
    }

    public boolean defeated() {
        return this.phase() == 4 && this.health <= 0.001f;
    }
}

