/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror.horror;

public enum EncounterType {
    DISTANT_WATCHER(19, 0, 160, 0),
    STALKING(12, 12, 280, 0),
    CORNER_PEEK(13, 5, 220, 0),
    BEHIND_YOU(9, 22, 380, 1),
    CEILING_CRAWL(8, 15, 300, 0),
    TUNNEL_PROBE(12, 8, 230, 0),
    PASSING_SHAPE(10, 10, 250, 0),
    FALSE_RETURN(10, 0, 170, 2),
    MEMORY_ECHO(8, 18, 380, 2),
    VANISHING_TRACE(9, 8, 270, 2),
    PHANTOM_BARRIER(7, 20, 390, 2),
    SENSOR_DRIFT(7, 15, 330, 2),
    FOOTSTEPS(15, 0, 180, 3),
    DISTANT_KNOCK(13, 0, 220, 3),
    DOOR_SEAL(4, 35, 780, 4),
    FACE(2, 58, 1200, 5),
    PURSUIT(3, 62, 1100, 5),
    MEMORY_STORM(1, 72, 3600, 5),
    EXTRA_STEP(10, 0, 180, 3),
    SECOND_PACE(8, 5, 240, 3),
    AFTER_PULSE(7, 8, 260, 2),
    ANSWERING_BREATH(7, 12, 300, 3),
    STRAIGHT_TRACE(7, 8, 280, 2),
    WALL_REPLY(8, 5, 300, 3),
    EMPTY_DOORWAY(7, 8, 300, 3),
    WRONG_DISTANCE(8, 5, 270, 3),
    DOOR_HAND(6, 14, 340, 0),
    HEAD_OVER_WALL(5, 18, 400, 0),
    BACK_TURN(6, 20, 380, 0),
    EXTRA_JOINTS(4, 24, 500, 0),
    UNDER_BED(4, 26, 600, 0),
    RISING_HEIGHT(5, 22, 420, 0),
    COUNTER_TURN(6, 15, 340, 0),
    WORK_WATCHER(7, 8, 320, 0),
    RETREATING_PEEK(7, 14, 360, 0),
    FUTURE_RECORD(4, 25, 600, 2),
    NEGATIVE_SHAPE(6, 20, 480, 2),
    ROUTE_EDIT(5, 25, 500, 2),
    DOUBLE_ROOM(5, 25, 520, 2),
    LATE_COLOR(7, 10, 320, 2),
    MISSING_MIDDLE(5, 25, 480, 2),
    TURNING_RECORD(5, 28, 540, 2),
    FALSE_FLOOR(6, 15, 430, 2),
    INSIDE_WALL(4, 30, 600, 2),
    REPEATED_RECORD(5, 24, 600, 2),
    CLOSING_DOOR(6, 20, 450, 4),
    RETURNED_BLOCK(5, 22, 500, 4),
    EMPTY_NICHE(4, 30, 700, 4),
    GROWING_PASSAGE(3, 38, 900, 4),
    SHIFTED_ITEM(6, 16, 400, 4),
    TOUCH(3, 38, 780, 4),
    LOCKED_ROOM(1, 62, 1800, 5),
    FALSE_EXITS(1, 65, 2100, 5),
    DISARM(1, 60, 2100, 5),
    PASSAGE_CLAIM(1, 65, 2000, 5),
    POWER_CUT(2, 45, 1000, 4),
    RECORD_STRIKE(1, 64, 2000, 5),
    HEAVY_SHOULDERS(3, 42, 850, 4),
    ANGRY_RETURN(1, 70, 2400, 5),
    BASE_SIEGE(1, 75, 7200, 5),
    REPEATING_ROOMS(1, 72, 6000, 5),
    PLAYER_DOUBLE(3, 36, 900, 0),
    LEARNED_TRICK(2, 50, 1500, 4),
    LAST_CORRIDOR(1, 75, 6000, 5),
    CONTACT(1, 78, 7200, 5);

    public final int weight;
    public final int minimumTension;
    public final int cooldownSeconds;
    public final int family;

    private EncounterType(int weight, int minimumTension, int cooldownSeconds, int family) {
        this.weight = weight;
        this.minimumTension = minimumTension;
        this.cooldownSeconds = cooldownSeconds;
        this.family = family;
    }

    public boolean intense() {
        return this.family == 5;
    }

    public boolean enabled() {
        return this != INSIDE_WALL && this != SHIFTED_ITEM;
    }

    public boolean soundOnly() {
        return this.family == 3;
    }

    public boolean scripted() {
        return this.ordinal() >= EXTRA_STEP.ordinal();
    }

    public boolean changesWorld() {
        return switch (this) {
            case DOOR_SEAL, CLOSING_DOOR, RETURNED_BLOCK, EMPTY_NICHE, GROWING_PASSAGE, LOCKED_ROOM, PASSAGE_CLAIM, BASE_SIEGE -> true;
            default -> false;
        };
    }

    public boolean chases() {
        return switch (this) {
            case LOCKED_ROOM, PASSAGE_CLAIM, PURSUIT, FALSE_EXITS, RECORD_STRIKE, ANGRY_RETURN, CONTACT -> true;
            default -> false;
        };
    }

    public static EncounterType byId(int id) {
        return id >= 0 && id < EncounterType.values().length ? EncounterType.values()[id] : DISTANT_WATCHER;
    }
}

