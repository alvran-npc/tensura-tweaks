package com.example.tensuramobtweaks.config;

import com.example.tensuramobtweaks.EntityIds;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Config COMMON: tensura_mob_tweaks-common.toml */
public final class TweaksConfig {
    public static final ModConfigSpec SPEC;

    // --- toggle fitur ---
    public static final ModConfigSpec.BooleanValue LEECH_LIZARD_NEUTRAL;
    public static final ModConfigSpec.BooleanValue BARGHEST_NEUTRAL;
    public static final ModConfigSpec.BooleanValue BARGHEST_CHASE_RUNNING;
    public static final ModConfigSpec.BooleanValue HOUND_DOG_NEUTRAL;
    public static final ModConfigSpec.BooleanValue HOUND_DOG_SPIRIT_WORLD_ONLY;

    // --- dimensi tempat mob bersifat netral (kosong = semua dimensi) ---
    public static final ModConfigSpec.ConfigValue<List<? extends String>> LEECH_LIZARD_NEUTRAL_DIMS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BARGHEST_NEUTRAL_DIMS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> HOUND_DOG_NEUTRAL_DIMS;

    // --- tuning ---
    public static final ModConfigSpec.DoubleValue BARGHEST_DETECTION_RANGE;
    public static final ModConfigSpec.DoubleValue AGGRO_RELEASE_DISTANCE;
    public static final ModConfigSpec.IntValue AGGRO_MEMORY_SECONDS;
    public static final ModConfigSpec.BooleanValue BLOCK_UNPROVOKED_DAMAGE;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> KEEP_TARGET_GOAL_FRAGMENTS;

    // --- ID (override tanpa compile ulang) ---
    public static final ModConfigSpec.ConfigValue<String> LEECH_LIZARD_ID;
    public static final ModConfigSpec.ConfigValue<String> BARGHEST_ID;
    public static final ModConfigSpec.ConfigValue<String> HOUND_DOG_ID;
    public static final ModConfigSpec.ConfigValue<String> SPIRIT_WORLD_DIMENSION;

    public static final ModConfigSpec.BooleanValue DEBUG_LOG;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Toggle fitur").push("features");
        LEECH_LIZARD_NEUTRAL = b.comment("Leech Lizard netral (hanya membalas penyerang).")
                .define("leechLizardNeutral", true);
        BARGHEST_NEUTRAL = b.comment("Barghest netral di dimensi pada barghestNeutralDimensions.")
                .define("barghestNeutral", true);
        BARGHEST_CHASE_RUNNING = b.comment("Barghest netral mengejar player yang sprint. Sneak = dilepas.")
                .define("barghestChaseRunningPlayers", true);
        HOUND_DOG_NEUTRAL = b.comment("Hound Dog netral di dimensi pada houndDogNeutralDimensions (di dimensi lain tetap hostile).")
                .define("houndDogNeutral", true);
        HOUND_DOG_SPIRIT_WORLD_ONLY = b.comment("Jika true: spawn ALAMI Hound Dog hanya di Spirit World. Default false karena Hound Dog boleh ada di Overworld (netral).")
                .define("houndDogSpiritWorldOnly", false);
        b.pop();

        b.comment("Dimensi tempat mob NETRAL. Di dimensi lain perilaku asli mod tidak diubah. List kosong = semua dimensi.").push("dimensions");
        LEECH_LIZARD_NEUTRAL_DIMS = dimList(b, "leechLizardNeutralDimensions", List.of());
        BARGHEST_NEUTRAL_DIMS = dimList(b, "barghestNeutralDimensions", List.of("minecraft:overworld"));
        HOUND_DOG_NEUTRAL_DIMS = dimList(b, "houndDogNeutralDimensions", List.of("minecraft:overworld"));
        b.pop();

        b.comment("Tuning perilaku").push("behavior");
        BARGHEST_DETECTION_RANGE = b.comment("Jarak deteksi (blok) Barghest terhadap player yang berlari.")
                .defineInRange("barghestDetectionRange", 16.0D, 1.0D, 128.0D);
        AGGRO_RELEASE_DISTANCE = b.comment("Jarak (blok) di mana mob netral melepas target pembalasan.")
                .defineInRange("aggroReleaseDistance", 40.0D, 4.0D, 256.0D);
        AGGRO_MEMORY_SECONDS = b.comment("Detik mob netral mengingat penyerang yang tidak terlihat.")
                .defineInRange("aggroMemorySeconds", 10, 1, 600);
        BLOCK_UNPROVOKED_DAMAGE = b.comment("Jaring pengaman terakhir: batalkan damage dari mob netral ke player yang tidak memprovokasi (mis. serangan sentuh/AI custom).")
                .define("blockUnprovokedDamage", true);
        KEEP_TARGET_GOAL_FRAGMENTS = b.comment("Target goal yang nama class-nya mengandung salah satu teks ini TIDAK dihapus (mis. goal pembela pemilik untuk mob jinak).")
                .defineListAllowEmpty("keepTargetGoalNameFragments", List.of("Owner"), () -> "Owner", o -> o instanceof String);
        b.pop();

        b.comment("ID registry. DEFAULT BELUM DIVERIFIKASI. Pakai /tensuratweaks find <teks> dan /tensuratweaks inspect di game untuk mencari ID asli.").push("ids");
        LEECH_LIZARD_ID = b.define("leechLizardEntityId", EntityIds.LEECH_LIZARD.toString(), TweaksConfig::validId);
        BARGHEST_ID = b.define("barghestEntityId", EntityIds.BARGHEST.toString(), TweaksConfig::validId);
        HOUND_DOG_ID = b.define("houndDogEntityId", EntityIds.HOUND_DOG.toString(), TweaksConfig::validId);
        SPIRIT_WORLD_DIMENSION = b.define("spiritWorldDimensionId", EntityIds.SPIRIT_WORLD.toString(), TweaksConfig::validId);
        b.pop();

        DEBUG_LOG = b.comment("Log debug (daftar target goal mob yang dimodifikasi).").define("debugLog", false);

        SPEC = b.build();
    }

    private TweaksConfig() {}

    private static ModConfigSpec.ConfigValue<List<? extends String>> dimList(ModConfigSpec.Builder b, String name, List<String> def) {
        return b.defineListAllowEmpty(name, def, () -> "minecraft:overworld", TweaksConfig::validId);
    }

    private static boolean validId(Object o) {
        return o instanceof String s && ResourceLocation.tryParse(s) != null;
    }

    /** List kosong = berlaku di semua dimensi. */
    public static boolean inDimensions(ModConfigSpec.ConfigValue<List<? extends String>> list, ResourceLocation dim) {
        List<? extends String> values = list.get();
        if (values.isEmpty()) return true;
        String d = dim.toString();
        for (String s : values) {
            if (d.equals(s)) return true;
        }
        return false;
    }

    @Nullable public static ResourceLocation leechLizardId() { return ResourceLocation.tryParse(LEECH_LIZARD_ID.get()); }
    @Nullable public static ResourceLocation barghestId()    { return ResourceLocation.tryParse(BARGHEST_ID.get()); }
    @Nullable public static ResourceLocation houndDogId()    { return ResourceLocation.tryParse(HOUND_DOG_ID.get()); }
    @Nullable public static ResourceLocation spiritWorldId() { return ResourceLocation.tryParse(SPIRIT_WORLD_DIMENSION.get()); }
}
