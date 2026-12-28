/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.sound;

public enum PresenceCue {
    CALM("presence_calm", 9, 0.65f, true),
    ALERT("presence_alert", 9, 0.8f, true),
    APPROACH("presence_approach", 16, 0.8f, true),
    NEAR("presence_near", 11, 0.85f, true),
    WARNING("presence_warning", 11, 0.8f, true),
    QUIET_WARNING("presence_quiet_warning", 23, 0.55f, true),
    DOUBT("presence_doubt", 19, 0.6f, true),
    DREAD("presence_dread", 10, 0.8f, true),
    ANGER("presence_anger", 52, 0.75f, true),
    FURY("presence_fury", 10, 1.0f, true),
    CHASE("presence_chase", 10, 0.95f, true),
    UNDERTONE("presence_undertone", 50, 0.45f, true),
    PRESSURE("presence_pressure", 50, 0.5f, true),
    DATA_BREATH("data_breath", 5, 0.65f, false),
    BONE_REPLY("bone_reply", 4, 0.8f, false),
    BROKEN_LULL("broken_lull", 8, 0.7f, false),
    RED_PULSE("red_pulse", 6, 0.9f, false),
    NODE_BREAK("node_break", 2, 0.85f, false),
    ARRIVAL_DROP("arrival_drop", 12, 0.75f, false),
    AMBIENT("ambient_corruption", 120, 0.06f, false),
    DATA_LANCE("data_lance", 2, 1.0f, false),
    RIFT_JUMP("rift_jump", 1, 0.85f, false),
    BOSS_FRENZY("boss_frenzy", 10, 1.0f, false),
    NEW_DESPAIR_A("new_despair_a", 12, 1.0f, true),
    NEW_DESPAIR_B("new_despair_b", 28, 1.0f, true),
    NEW_DISTANT_NEAR("new_distant_near", 30, 1.0f, true),
    NEW_DISTANT("new_distant", 12, 1.0f, true),
    NEW_MOVE_A("new_move_a", 13, 1.0f, true),
    NEW_MOVE_B("new_move_b", 181, 1.0f, true),
    NEW_WARNING_LONG("new_warning_long", 20, 1.0f, true),
    NEW_DREAD_A("new_dread_a", 97, 1.0f, true),
    NEW_DREAD_B("new_dread_b", 88, 1.0f, true),
    NEW_CONTACT("new_contact", 5, 1.0f, false),
    NEW_CONTACT_A("new_contact_a", 2, 1.0f, false),
    NEW_CONTACT_B("new_contact_b", 3, 1.0f, false),
    NEW_DECAY_1("new_decay_1", 9, 1.0f, true),
    NEW_DECAY_2("new_decay_2", 10, 1.0f, true),
    NEW_DECAY_3("new_decay_3", 6, 1.0f, true),
    NEW_DECAY_4("new_decay_4", 5, 1.0f, false),
    NEW_DECAY_5("new_decay_5", 5, 1.0f, false),
    NEW_STAB("new_stab", 1, 1.0f, false),
    NEW_WHISPER("new_whisper", 1, 1.0f, false),
    NEW_GLITCH_ARRIVAL("new_glitch_arrival", 19, 1.0f, true),
    NEW_CLOSE_ALERT("new_close_alert", 13, 1.0f, true),
    NEW_SOFT_ARRIVAL("new_soft_arrival", 14, 1.0f, true),
    NEW_DREAD_ARRIVAL_1("new_dread_arrival_1", 11, 1.0f, true),
    NEW_DREAD_ARRIVAL_2("new_dread_arrival_2", 13, 1.0f, true),
    NEW_DREAD_ARRIVAL_3("new_dread_arrival_3", 11, 1.0f, true),
    NEW_ANXIOUS("new_anxious", 27, 1.0f, true),
    NEW_WARNING_SHORT("new_warning_short", 1, 1.0f, false),
    NEW_ANGER_A("new_anger_a", 13, 1.0f, true),
    NEW_ANGER_B("new_anger_b", 5, 1.0f, false),
    NEW_TERROR("new_terror", 13, 1.0f, true),
    NEW_WARNING("new_warning", 8, 1.0f, true),
    NEW_SHARP_A("new_sharp_a", 3, 1.0f, false),
    NEW_SHARP_B("new_sharp_b", 3, 1.0f, false),
    NEW_CLOSE_DREAD("new_close_dread", 5, 1.0f, false);

    public final String path;
    public final int seconds;
    public final float gain;
    public final boolean voice;

    private PresenceCue(String path, int seconds, float gain, boolean voice) {
        this.path = path;
        this.seconds = seconds;
        this.gain = gain;
        this.voice = voice;
    }

    public int code() {
        return 16 + this.ordinal();
    }

    public static PresenceCue fromCode(int code) {
        return code >= 16 && code < 16 + PresenceCue.values().length ? PresenceCue.values()[code - 16] : null;
    }
}

