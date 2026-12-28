/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraftforge.registries.DeferredRegister
 *  net.minecraftforge.registries.ForgeRegistries
 *  net.minecraftforge.registries.IForgeRegistry
 *  net.minecraftforge.registries.RegistryObject
 */
package com.lidarhorror.sound;

import com.lidarhorror.sound.PresenceCue;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.SOUND_EVENTS, (String)"lidar");
    public static final RegistryObject<SoundEvent> LOCAL_LOOP = ModSounds.sound("scan_local_loop");
    public static final RegistryObject<SoundEvent> SWEEP_LOOP = ModSounds.sound("scan_sweep_loop");
    public static final RegistryObject<SoundEvent> SPHERE_SCAN = ModSounds.sound("scan_360");
    public static final RegistryObject<SoundEvent> INVERSE_LOCAL = ModSounds.sound("scan_local_inverse");
    public static final RegistryObject<SoundEvent> INVERSE_SWEEP = ModSounds.sound("scan_sweep_inverse");
    public static final RegistryObject<SoundEvent> INVERSE_SPHERE = ModSounds.sound("scan_360_inverse");
    public static final List<RegistryObject<SoundEvent>> HITS = IntStream.rangeClosed(1, 5).mapToObj(i -> ModSounds.sound("entity_hit_" + i)).toList();
    public static final RegistryObject<SoundEvent> HIT_CRACK = ModSounds.sound("hit_crack");
    public static final RegistryObject<SoundEvent> HIT_STAMP = ModSounds.sound("hit_stamp");
    public static final RegistryObject<SoundEvent> HIT_FAILURE = ModSounds.sound("hit_failure");
    public static final RegistryObject<SoundEvent> HIT_RECOVERY = ModSounds.sound("hit_recovery");
    public static final RegistryObject<SoundEvent> HIT_FACE = ModSounds.sound("hit_face");
    public static final RegistryObject<SoundEvent> HIT_FRAME = ModSounds.sound("hit_frame");
    public static final RegistryObject<SoundEvent> HIT_END = ModSounds.sound("hit_end");
    public static final RegistryObject<SoundEvent> HIT_VOID = ModSounds.sound("hit_void");
    public static final RegistryObject<SoundEvent> FACE_DETECTED = ModSounds.sound("face_detected");
    public static final RegistryObject<SoundEvent> DEBUG_SCAN = ModSounds.sound("debug_scan");
    public static final RegistryObject<SoundEvent> DEBUG_UNFOUND = ModSounds.sound("debug_unfound");
    public static final RegistryObject<SoundEvent> DEBUG_CONFIRM = ModSounds.sound("debug_confirm");
    public static final RegistryObject<SoundEvent> DEBUG_REPAIR_1 = ModSounds.sound("debug_repair_1");
    public static final RegistryObject<SoundEvent> DEBUG_REPAIR_2 = ModSounds.sound("debug_repair_2");
    public static final RegistryObject<SoundEvent> DEBUG_REPAIR_3 = ModSounds.sound("debug_repair_3");
    public static final RegistryObject<SoundEvent> DEBUG_ERROR = ModSounds.sound("debug_error");
    public static final RegistryObject<SoundEvent> DEBUG_RUN = ModSounds.sound("debug_run");
    public static final RegistryObject<SoundEvent> START = ModSounds.sound("scan_start");
    public static final RegistryObject<SoundEvent> SWEEP_START = ModSounds.sound("sweep_start");
    public static final RegistryObject<SoundEvent> COMPLETE = ModSounds.sound("scan_complete");
    public static final RegistryObject<SoundEvent> MODE = ModSounds.sound("mode_switch");
    public static final RegistryObject<SoundEvent> PRESENCE_STEP = ModSounds.sound("presence_step");
    public static final RegistryObject<SoundEvent> PRESENCE_KNOCK = ModSounds.sound("presence_knock");
    public static final RegistryObject<SoundEvent> PRESENCE_SCRAPE = ModSounds.sound("presence_scrape");
    public static final RegistryObject<SoundEvent> PRESENCE_SIGNAL = ModSounds.sound("presence_signal");
    public static final RegistryObject<SoundEvent> PRESENCE_BREATH = ModSounds.sound("presence_breath");
    public static final RegistryObject<SoundEvent> PRESENCE_OVERLOAD = ModSounds.sound("presence_overload");
    public static final RegistryObject<SoundEvent> FLESH_STEP = ModSounds.sound("flesh_step");
    public static final RegistryObject<SoundEvent> BRITTLE_BREAK = ModSounds.sound("brittle_break");
    public static final RegistryObject<SoundEvent> RED_STEP = ModSounds.sound("red_step");
    public static final RegistryObject<SoundEvent> BRITTLE_SOUND = ModSounds.sound("brittle_sound");
    public static final RegistryObject<SoundEvent> QUIET_STONE_SOUND = ModSounds.sound("quiet_stone_sound");
    public static final Map<PresenceCue, RegistryObject<SoundEvent>> CUES = new EnumMap<PresenceCue, RegistryObject<SoundEvent>>(PresenceCue.class);
    public static final Map<String, RegistryObject<SoundEvent>> BLOCK_AUDIO;

    public static SoundEvent block(String material, String action) {
        return (SoundEvent)BLOCK_AUDIO.get(material + "." + action).get();
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.lambda$static$0((ResourceLocation)new ResourceLocation("lidar", name)));
    }

    static {
        for (PresenceCue cue : PresenceCue.values()) {
            CUES.put(cue, ModSounds.sound(cue.path));
        }
        BLOCK_AUDIO = new LinkedHashMap<String, RegistryObject<SoundEvent>>();
        for (String material : List.of("bone_block", "honey_block", "amethyst_block", "wart_block")) {
            for (String action : List.of("break", "step", "place", "hit", "fall")) {
                BLOCK_AUDIO.put(material + "." + action, ModSounds.sound("block_" + material + "_" + action));
            }
        }
    }
}

