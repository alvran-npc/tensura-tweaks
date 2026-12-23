package com.example.tensuramobtweaks;

import com.example.tensuramobtweaks.config.TweaksConfig;
import com.example.tensuramobtweaks.event.DebugCommands;
import com.example.tensuramobtweaks.event.MobBehaviorEvents;
import com.example.tensuramobtweaks.event.SpawnRestrictionEvents;
import com.example.tensuramobtweaks.event.StartupValidationEvents;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Entry point. Tidak ada kode client di sini: aman untuk dedicated server.
 */
@Mod(TensuraMobTweaks.MOD_ID)
public class TensuraMobTweaks {
    public static final String MOD_ID = "tensura_mob_tweaks";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TensuraMobTweaks(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, TweaksConfig.SPEC);

        // Semua handler berjalan di game bus (NeoForge.EVENT_BUS) dan hanya menyentuh sisi server.
        NeoForge.EVENT_BUS.addListener(MobBehaviorEvents::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(MobBehaviorEvents::onChangeTarget);
        NeoForge.EVENT_BUS.addListener(MobBehaviorEvents::onEntityTick);
        NeoForge.EVENT_BUS.addListener(MobBehaviorEvents::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(DebugCommands::onRegister);
        NeoForge.EVENT_BUS.addListener(SpawnRestrictionEvents::onFinalizeSpawn);
        NeoForge.EVENT_BUS.addListener(SpawnRestrictionEvents::onPositionCheck);
        NeoForge.EVENT_BUS.addListener(StartupValidationEvents::onServerStarted);

        LOGGER.info("Tensura Mob Tweaks loaded.");
    }
}
