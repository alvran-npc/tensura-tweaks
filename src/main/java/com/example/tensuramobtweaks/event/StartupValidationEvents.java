package com.example.tensuramobtweaks.event;

import com.example.tensuramobtweaks.TensuraMobTweaks;
import com.example.tensuramobtweaks.config.TweaksConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Memberi peringatan jelas di log jika ID di config tidak ditemukan (null-safe, tidak crash). */
public final class StartupValidationEvents {
    private StartupValidationEvents() {}

    public static void onServerStarted(ServerStartedEvent event) {
        checkEntity("leechLizardEntityId", TweaksConfig.leechLizardId());
        checkEntity("barghestEntityId", TweaksConfig.barghestId());
        checkEntity("houndDogEntityId", TweaksConfig.houndDogId());

        MinecraftServer server = event.getServer();
        ResourceLocation dim = TweaksConfig.spiritWorldId();
        if (dim == null || server.getLevel(ResourceKey.create(Registries.DIMENSION, dim)) == null) {
            TensuraMobTweaks.LOGGER.warn("[config] spiritWorldDimensionId '{}' tidak ditemukan. "
                    + "Pembatasan Hound Dog NON-AKTIF (fail-open) sampai ID benar.", dim);
        }
    }

    private static void checkEntity(String option, ResourceLocation id) {
        if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            TensuraMobTweaks.LOGGER.warn("[config] {} '{}' tidak ada di registry entity. "
                    + "Tweak untuk entity ini tidak akan berjalan. Cek ID di jar Tensura.", option, id);
        }
    }
}
