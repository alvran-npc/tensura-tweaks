package com.example.tensuramobtweaks.config;

import com.example.tensuramobtweaks.EntityIds;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

/** Config COMMON: tensura_mob_tweaks-common.toml */
public final class TweaksConfig {
    public static final ModConfigSpec SPEC;

    // --- toggle fitur ---
    public static final ModConfigSpec.BooleanValue LEECH_LIZARD_NEUTRAL;
    public static final ModConfigSpec.BooleanValue BARGHEST_NEUTRAL;
    public static final ModConfigSpec.BooleanValue BARGHEST_CHASE_RUNNING;
    public static final ModConfigSpec.BooleanValue HOUND_DOG_SPIRIT_WORLD_ONLY;

    // --- tuning ---
    public static final ModConfigSpec.DoubleValue BARGHEST_DETECTION_RANGE;
    public static final ModConfigSpec.DoubleValue AGGRO_RELEASE_DISTANCE;
    public static final ModConfigSpec.IntValue AGGRO_MEMORY_SECONDS;

    // --- ID (override tanpa compile ulang) ---
    public static final ModConfigSpec.ConfigValue<String> LEECH_LIZARD_ID;
    public static final ModConfigSpec.ConfigValue<String> BARGHEST_ID;
    public static final ModConfigSpec.ConfigValue<String> HOUND_DOG_ID;
    public static final ModConfigSpec.ConfigValue<String> SPIRIT_WORLD_DIMENSION;

    public static final ModConfigSpec.BooleanValue DEBUG_LOG;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Toggle fitur").push("features");
        LEECH_LIZARD_NEUTRAL = b.comment("Leech Lizard jadi netral (hanya membalas penyerang).")
                .define("leechLizardNeutral", true);
        BARGHEST_NEUTRAL = b.comment("Barghest jadi netral (hanya membalas penyerang).")
                .define("barghestNeutral", true);
        BARGHEST_CHASE_RUNNING = b.comment("Barghest netral mengejar player yang sprint. Sneak = dilepas. Butuh barghestNeutral=true.")
                .define("barghestChaseRunningPlayers", true);
        HOUND_DOG_SPIRIT_WORLD_ONLY = b.comment("Spawn alami Hound Dog hanya di Spirit World. Spawn egg/command/spawner tidak diblokir.")
                .define("houndDogSpiritWorldOnly", true);
        b.pop();

        b.comment("Tuning perilaku").push("behavior");
        BARGHEST_DETECTION_RANGE = b.comment("Jarak deteksi (blok) Barghest terhadap player yang berlari.")
                .defineInRange("barghestDetectionRange", 16.0D, 1.0D, 128.0D);
        AGGRO_RELEASE_DISTANCE = b.comment("Jarak (blok) di mana mob netral melepas target pembalasan.")
                .defineInRange("aggroReleaseDistance", 40.0D, 4.0D, 256.0D);
        AGGRO_MEMORY_SECONDS = b.comment("Detik mob netral mengingat penyerang yang tidak terlihat sebelum melepas target.")
                .defineInRange("aggroMemorySeconds", 10, 1, 600);
        b.pop();

        b.comment("ID registry. NILAI DEFAULT BELUM DIVERIFIKASI: cek jar Tensura (lihat README) lalu ubah di sini.").push("ids");
        LEECH_LIZARD_ID = b.define("leechLizardEntityId", EntityIds.LEECH_LIZARD.toString(), TweaksConfig::validId);
        BARGHEST_ID = b.define("barghestEntityId", EntityIds.BARGHEST.toString(), TweaksConfig::validId);
        HOUND_DOG_ID = b.define("houndDogEntityId", EntityIds.HOUND_DOG.toString(), TweaksConfig::validId);
        SPIRIT_WORLD_DIMENSION = b.define("spiritWorldDimensionId", EntityIds.SPIRIT_WORLD.toString(), TweaksConfig::validId);
        b.pop();

        DEBUG_LOG = b.comment("Log debug (daftar target goal mob yang dimodifikasi).").define("debugLog", false);

        SPEC = b.build();
    }

    private TweaksConfig() {}

    private static boolean validId(Object o) {
        return o instanceof String s && ResourceLocation.tryParse(s) != null;
    }

    @Nullable public static ResourceLocation leechLizardId() { return ResourceLocation.tryParse(LEECH_LIZARD_ID.get()); }
    @Nullable public static ResourceLocation barghestId()    { return ResourceLocation.tryParse(BARGHEST_ID.get()); }
    @Nullable public static ResourceLocation houndDogId()    { return ResourceLocation.tryParse(HOUND_DOG_ID.get()); }
    @Nullable public static ResourceLocation spiritWorldId() { return ResourceLocation.tryParse(SPIRIT_WORLD_DIMENSION.get()); }
}
