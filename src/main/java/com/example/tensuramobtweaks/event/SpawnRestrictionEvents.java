package com.example.tensuramobtweaks.event;

import com.example.tensuramobtweaks.config.TweaksConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/**
 * Hound Dog: spawn alami hanya di Spirit World.
 * Spawn egg, /summon, spawner, dll. (bukan tipe alami) TIDAK diblokir.
 */
public final class SpawnRestrictionEvents {
    private SpawnRestrictionEvents() {}

    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (shouldBlock(event.getEntity(), event.getLevel().getLevel(), event.getSpawnType())) {
            event.setSpawnCancelled(true);
        }
    }

    /** Penolakan lebih awal (sebelum entity dibuat penuh). FinalizeSpawn tetap jadi jaring terakhir. */
    public static void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        if (shouldBlock(event.getEntity(), event.getLevel().getLevel(), event.getSpawnType())) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    private static boolean shouldBlock(Mob mob, ServerLevel level, MobSpawnType type) {
        if (!TweaksConfig.HOUND_DOG_SPIRIT_WORLD_ONLY.get()) return false;
        if (!isNaturalSpawn(type)) return false;

        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (key == null || !key.equals(TweaksConfig.houndDogId())) return false;

        ResourceLocation allowed = TweaksConfig.spiritWorldId();
        if (allowed == null) return false;

        // Fail-open: jika ID dimensi di config salah / tidak ada, jangan blokir apa pun.
        ResourceKey<net.minecraft.world.level.Level> allowedKey = ResourceKey.create(Registries.DIMENSION, allowed);
        if (level.getServer().getLevel(allowedKey) == null) return false;

        return !level.dimension().location().equals(allowed);
    }

    private static boolean isNaturalSpawn(MobSpawnType type) {
        return type == MobSpawnType.NATURAL
                || type == MobSpawnType.CHUNK_GENERATION
                || type == MobSpawnType.PATROL;
    }
}
