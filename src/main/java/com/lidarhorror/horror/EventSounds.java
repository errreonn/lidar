/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.phys.Vec3
 */
package com.lidarhorror.horror;

import com.lidarhorror.horror.EncounterType;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.sound.PresenceCue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public class EventSounds {
    public static PresenceCue pick(EncounterType type, long seed) {
        PresenceCue[] presenceCueArray;
        switch (type) {
            case MEMORY_ECHO: 
            case FUTURE_RECORD: 
            case DOUBLE_ROOM: 
            case REPEATED_RECORD: {
                PresenceCue[] presenceCueArray2 = new PresenceCue[4];
                presenceCueArray2[0] = PresenceCue.NEW_SOFT_ARRIVAL;
                presenceCueArray2[1] = PresenceCue.NEW_DREAD_ARRIVAL_1;
                presenceCueArray2[2] = PresenceCue.NEW_DREAD_ARRIVAL_2;
                presenceCueArray = presenceCueArray2;
                presenceCueArray2[3] = PresenceCue.NEW_DREAD_ARRIVAL_3;
                break;
            }
            case VANISHING_TRACE: 
            case STRAIGHT_TRACE: {
                PresenceCue[] presenceCueArray3 = new PresenceCue[5];
                presenceCueArray3[0] = PresenceCue.NEW_DECAY_1;
                presenceCueArray3[1] = PresenceCue.NEW_DECAY_2;
                presenceCueArray3[2] = PresenceCue.NEW_DECAY_3;
                presenceCueArray3[3] = PresenceCue.NEW_DECAY_4;
                presenceCueArray = presenceCueArray3;
                presenceCueArray3[4] = PresenceCue.NEW_DECAY_5;
                break;
            }
            case SENSOR_DRIFT: 
            case AFTER_PULSE: 
            case MISSING_MIDDLE: {
                PresenceCue[] presenceCueArray4 = new PresenceCue[3];
                presenceCueArray4[0] = PresenceCue.NEW_SHARP_A;
                presenceCueArray4[1] = PresenceCue.NEW_SHARP_B;
                presenceCueArray = presenceCueArray4;
                presenceCueArray4[2] = PresenceCue.NEW_WHISPER;
                break;
            }
            case FACE: 
            case DOOR_SEAL: 
            case HEAVY_SHOULDERS: {
                PresenceCue[] presenceCueArray5 = new PresenceCue[5];
                presenceCueArray5[0] = PresenceCue.NEW_CONTACT;
                presenceCueArray5[1] = PresenceCue.NEW_CONTACT_A;
                presenceCueArray5[2] = PresenceCue.NEW_CONTACT_B;
                presenceCueArray5[3] = PresenceCue.NEW_CLOSE_DREAD;
                presenceCueArray = presenceCueArray5;
                presenceCueArray5[4] = PresenceCue.NEW_STAB;
                break;
            }
            case PURSUIT: 
            case PASSAGE_CLAIM: 
            case RECORD_STRIKE: {
                PresenceCue[] presenceCueArray6 = new PresenceCue[3];
                presenceCueArray6[0] = PresenceCue.NEW_MOVE_A;
                presenceCueArray6[1] = PresenceCue.NEW_MOVE_B;
                presenceCueArray = presenceCueArray6;
                presenceCueArray6[2] = PresenceCue.NEW_GLITCH_ARRIVAL;
                break;
            }
            case ANSWERING_BREATH: 
            case LOCKED_ROOM: 
            case LEARNED_TRICK: {
                PresenceCue[] presenceCueArray7 = new PresenceCue[4];
                presenceCueArray7[0] = PresenceCue.NEW_CLOSE_ALERT;
                presenceCueArray7[1] = PresenceCue.NEW_WARNING_SHORT;
                presenceCueArray7[2] = PresenceCue.NEW_WARNING;
                presenceCueArray = presenceCueArray7;
                presenceCueArray7[3] = PresenceCue.NEW_WARNING_LONG;
                break;
            }
            case POWER_CUT: 
            case DISARM: {
                PresenceCue[] presenceCueArray8 = new PresenceCue[3];
                presenceCueArray8[0] = PresenceCue.NEW_DISTANT_NEAR;
                presenceCueArray8[1] = PresenceCue.NEW_DISTANT;
                presenceCueArray = presenceCueArray8;
                presenceCueArray8[2] = PresenceCue.NEW_MOVE_A;
                break;
            }
            case MEMORY_STORM: {
                PresenceCue[] presenceCueArray9 = new PresenceCue[3];
                presenceCueArray9[0] = PresenceCue.NEW_TERROR;
                presenceCueArray9[1] = PresenceCue.NEW_GLITCH_ARRIVAL;
                presenceCueArray = presenceCueArray9;
                presenceCueArray9[2] = PresenceCue.NEW_DREAD_A;
                break;
            }
            case ANGRY_RETURN: {
                PresenceCue[] presenceCueArray10 = new PresenceCue[4];
                presenceCueArray10[0] = PresenceCue.NEW_TERROR;
                presenceCueArray10[1] = PresenceCue.NEW_ANGER_A;
                presenceCueArray10[2] = PresenceCue.NEW_ANGER_B;
                presenceCueArray = presenceCueArray10;
                presenceCueArray10[3] = PresenceCue.NEW_GLITCH_ARRIVAL;
                break;
            }
            case BASE_SIEGE: 
            case CONTACT: 
            case NEGATIVE_SHAPE: {
                PresenceCue[] presenceCueArray11 = new PresenceCue[5];
                presenceCueArray11[0] = PresenceCue.NEW_DESPAIR_A;
                presenceCueArray11[1] = PresenceCue.NEW_DESPAIR_B;
                presenceCueArray11[2] = PresenceCue.NEW_DREAD_A;
                presenceCueArray11[3] = PresenceCue.NEW_DREAD_B;
                presenceCueArray = presenceCueArray11;
                presenceCueArray11[4] = PresenceCue.NEW_ANXIOUS;
                break;
            }
            default: {
                PresenceCue[] presenceCueArray12 = new PresenceCue[1];
                presenceCueArray = presenceCueArray12;
                presenceCueArray12[0] = PresenceCue.NEW_WHISPER;
            }
        }
        PresenceCue[] cues = presenceCueArray;
        return cues[Math.floorMod(seed, cues.length)];
    }

    public static void play(ServerPlayer player, int source, EncounterType type, Vec3 at, long seed, float strength) {
        HorrorNetwork.send(player, new HorrorMessage(4, source, EventSounds.pick(type, seed).code(), at.x, at.y, at.z, 0.0f, 1.0f, 0, seed, strength));
    }

    public static void move(ServerPlayer player, int source, Vec3 at, float strength) {
        HorrorNetwork.send(player, new HorrorMessage(12, source, 0, at.x, at.y, at.z, 0.0f, 1.0f, 0, 0L, strength));
    }

    public static void replay(ServerPlayer player, int source, int kind, Vec3 at, float strength) {
        HorrorNetwork.send(player, new HorrorMessage(13, source, kind, at.x, at.y, at.z, 0.0f, 1.0f, 0, 0L, strength));
    }
}

