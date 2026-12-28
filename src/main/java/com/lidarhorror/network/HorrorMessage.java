/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.FriendlyByteBuf
 */
package com.lidarhorror.network;

import com.lidarhorror.horror.HitAftereffect;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import net.minecraft.network.FriendlyByteBuf;

public record HorrorMessage(int action, int id, int kind, double x, double y, double z, float yaw, float height, int duration, long seed, float strength) {
    public static final int HIT_EFFECT = 18;
    public static final int MANIFEST = 0;
    public static final int REMOVE = 1;
    public static final int CORRUPT = 2;
    public static final int ECHO = 3;
    public static final int SOUND = 4;
    public static final int RESET = 5;
    public static final int ARM_FACE = 6;
    public static final int ECHO_STORM = 7;
    public static final int MEMORY_EDIT = 8;
    public static final int POWER = 9;
    public static final int SOURCE_COLOR = 10;
    public static final int STOP_SOUND = 11;
    public static final int MOVE_SOUND = 12;
    public static final int REPLAY_SOUND = 13;
    public static final int WAVE = 14;
    public static final int BLIND_SECTOR = 15;
    public static final int ARM_DISARM = 16;
    public static final int CHASE_STATE = 17;

    public static HorrorMessage manifestation(Manifestation m) {
        return new HorrorMessage(0, m.id(), m.form().ordinal(), m.x(), m.y(), m.z(), m.yaw(), m.height(), m.durationTicks(), m.seed(), m.density());
    }

    public Manifestation form() {
        return new Manifestation(this.id, ManifestationForm.byId(this.kind), this.x, this.y, this.z, this.yaw, this.height, this.duration, this.seed, this.strength);
    }

    public void encode(FriendlyByteBuf b) {
        b.writeByte(this.action);
        b.writeVarInt(this.id);
        b.writeVarInt(this.kind);
        b.writeDouble(this.x);
        b.writeDouble(this.y);
        b.writeDouble(this.z);
        b.writeFloat(this.yaw);
        b.writeFloat(this.height);
        b.writeVarInt(this.duration);
        b.writeLong(this.seed);
        b.writeFloat(this.strength);
    }

    public static HorrorMessage decode(FriendlyByteBuf b) {
        HorrorMessage m;
        block7: {
            block6: {
                m = new HorrorMessage(b.readUnsignedByte(), b.readVarInt(), b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat(), b.readVarInt(), b.readLong(), b.readFloat());
                if (m.action < 0 || m.action > 18 || m.id < 0 || m.id > 1000000 || m.kind < 0) break block6;
                int n = m.kind;
                int n2 = m.action == 4 ? 256 : 64;
                if (!(n > n2 || !Double.isFinite(m.x) || !Double.isFinite(m.y) || !Double.isFinite(m.z) || Math.abs(m.x) > 3.0E7 || Math.abs(m.z) > 3.0E7 || Math.abs(m.y) > 4096.0 || !Float.isFinite(m.yaw) || !Float.isFinite(m.height) || !Float.isFinite(m.strength) || m.duration < 0 || m.duration > 2400 || m.strength < 0.0f) && !(m.strength > 1.0f)) break block7;
            }
            throw new IllegalArgumentException("Invalid horror packet");
        }
        if (m.action == 0 || m.action == 3 || m.action == 7) {
            m.form();
        }
        if ((m.action == 6 || m.action == 16 || m.action == 17) && m.id == 0) {
            throw new IllegalArgumentException("Missing encounter token");
        }
        if (m.action == 18 && (m.kind == 0 ? m.id != 0 || m.duration != 0 : m.id == 0 || HitAftereffect.byCode(m.kind) == null)) {
            throw new IllegalArgumentException("Invalid hit consequence");
        }
        return m;
    }
}

