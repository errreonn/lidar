/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.horror.CombatVisuals;
import com.lidarhorror.client.horror.DataLance;
import com.lidarhorror.client.horror.PresenceAudio;
import com.lidarhorror.client.sound.CorruptionAudio;

public class StoryClient {
    public static int day = 1;
    public static int bossSource;
    public static boolean won;
    public static boolean introduced;

    public static void update(int currentDay, boolean victory, int source, boolean arrived) {
        day = currentDay;
        won = victory;
        bossSource = source;
        introduced = arrived;
        if (victory) {
            PresenceAudio.stop();
            DataLance.clear();
            CombatVisuals.clear();
            CorruptionAudio.stopAmbient();
        }
    }

    public static void reset() {
        day = 1;
        introduced = false;
        won = false;
        bossSource = 0;
    }

    public static int anger() {
        return Math.max(0, (day - 13) / 2);
    }
}

