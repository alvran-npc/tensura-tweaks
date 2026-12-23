package com.example.tensuramobtweaks;

import net.minecraft.resources.ResourceLocation;

/**
 * ID DEFAULT entity & dimensi.
 *
 * !!! UNVERIFIED !!! Nilai ini belum diverifikasi dari jar Tensura.
 * Semuanya bisa dioverride lewat config (tensura_mob_tweaks-common.toml), tanpa compile ulang.
 * Cara verifikasi: lihat README.md bagian "Mencari ID".
 */
public final class EntityIds {
    private EntityIds() {}

    public static final ResourceLocation LEECH_LIZARD = ResourceLocation.parse("tensura:leech_lizard");   // VERIFY
    public static final ResourceLocation BARGHEST     = ResourceLocation.parse("tensura:barghest");       // VERIFY
    public static final ResourceLocation HOUND_DOG    = ResourceLocation.parse("tensura:hound_dog");      // VERIFY
    public static final ResourceLocation SPIRIT_WORLD = ResourceLocation.parse("tensura:spirit_world");   // VERIFY (dimension id)
}
