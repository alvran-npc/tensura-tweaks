# Tensura Mob Tweaks (NeoForge 1.21.1)

Addon server-safe: Leech Lizard netral, Barghest netral + mengejar player yang sprint, Hound Dog spawn alami hanya di Spirit World.

## Status penting (baca dulu)
- Kode **belum dikompilasi** di lingkungan pembuat (tidak ada akses ke maven NeoForge). Jalankan `./gradlew build` dan perbaiki bila ada nama API yang bergeser antar build NeoForge. Titik paling berisiko: `LivingChangeTargetEvent` (`getNewAboutToBeSetTarget`, `setCanceled`) dan `MobSpawnEvent.PositionCheck.Result`. Jika `PositionCheck` bermasalah, hapus listenernya; `FinalizeSpawnEvent` sudah cukup memblokir.
- **Semua ID (entity, dimensi, modId Tensura) adalah placeholder yang BELUM diverifikasi.** Lihat "Mencari ID".
- Gradle wrapper tidak disertakan. Salin `gradlew`, `gradlew.bat`, `gradle/` dari NeoForge MDK 1.21.1, atau jalankan `gradle wrapper --gradle-version 8.10.2`.

## Struktur
```
tensura_mob_tweaks/
├── build.gradle / settings.gradle / gradle.properties
├── src/main/templates/META-INF/neoforge.mods.toml     (di-expand dari gradle.properties)
├── src/main/resources/
│   ├── pack.mcmeta
│   └── data/tensura_mob_tweaks/neoforge/biome_modifier/
│       ├── remove_hound_dog_overworld.json
│       └── add_hound_dog_spirit_world.json
└── src/main/java/com/example/tensuramobtweaks/
    ├── TensuraMobTweaks.java
    ├── EntityIds.java
    ├── config/TweaksConfig.java
    ├── event/{MobBehaviorEvents, SpawnRestrictionEvents, StartupValidationEvents}.java
    ├── goal/{NeutralHurtByTargetGoal, TargetRunningPlayerGoal}.java
    └── mixin/   (kosong: Mixin tidak diperlukan)
```

## Mencari ID (wajib)
1. **modId & versi**: buka jar Tensura dengan 7-Zip/`unzip` -> `META-INF/neoforge.mods.toml` -> salin `modId` dan `version` ke `gradle.properties` (`tensura_mod_id`, `mythicism_mod_id`, rentang versi).
2. **ID entity**: di dalam game ketik `/summon ` lalu lihat autocomplete (`/summon tensura:` dst). Atau lihat `assets/<modId>/lang/en_us.json`, cari key `entity.<modId>.<id>`.
3. **Dimensi Spirit World**: ketik `/execute in ` lalu lihat autocomplete dimensi, atau lihat folder `data/<modId>/dimension/` di jar.
4. **Biome Spirit World**: folder `data/<modId>/worldgen/biome/`.
5. **Petunjuk terbaik**: lihat `data/<modId>/neoforge/biome_modifier/` di jar Tensura; file di sana menunjukkan ID Hound Dog dan biome tempat ia di-spawn aslinya.
6. Isi ID yang benar di `config/tensura_mob_tweaks-common.toml` (bagian `[ids]`). Tidak perlu compile ulang.
7. Biome modifier JSON: ganti semua `replace_me` (di `modid` condition, `entity_types`, `biomes`, `spawners.type`) dengan ID asli, lalu build ulang. Selama `replace_me` belum diganti, JSON itu otomatis diabaikan (aman). Peringatan: ID entity salah tanpa condition bisa membuat data load error, jadi pertahankan condition `mod_loaded`.

## Build
```
./gradlew build
```
Jar: `build/libs/tensura_mob_tweaks-1.0.0.jar` -> taruh di folder `mods/` bersama Tensura: Reincarnated dan Mythicism (server dan client).
Dev run: `./gradlew runClient` / `./gradlew runServer`.

## Config (`config/tensura_mob_tweaks-common.toml`)
`leechLizardNeutral`, `barghestNeutral`, `barghestChaseRunningPlayers`, `barghestDetectionRange`, `houndDogSpiritWorldOnly`, plus `aggroReleaseDistance`, `aggroMemorySeconds`, ID override, `debugLog`.

## Cara kerja ringkas
- `EntityJoinLevelEvent` (server-side): buang semua `NearestAttackableTargetGoal` & `HurtByTargetGoal` lama dari `targetSelector`, tambah `NeutralHurtByTargetGoal` (prioritas 1) dan, untuk Barghest, `TargetRunningPlayerGoal` (prioritas 2). Pengecekan `instanceof` mencegah goal ganda.
- `LivingChangeTargetEvent`: jaring pengaman, membatalkan targeting player yang bukan pembalasan / bukan pengejaran sah.
- Hound Dog: `FinalizeSpawnEvent` + `PositionCheck` hanya memblokir tipe spawn NATURAL / CHUNK_GENERATION / PATROL di luar Spirit World. Fail-open jika ID dimensi salah.

## Checklist uji in-game
- [ ] Log startup tidak menampilkan `[config] ... tidak ditemukan`.
- [ ] Leech Lizard: berdiri/mendekat sampai dekat -> tidak menyerang. Pukul -> membalas. Jauhi 40+ blok atau bunuh -> berhenti.
- [ ] Barghest: jalan biasa/diam -> diabaikan. Sprint dalam 16 blok -> mengejar. Tekan sneak saat dikejar -> berhenti & target lepas. Pukul saat sneak -> tetap membalas.
- [ ] Barghest tidak mengejar player creative/spectator.
- [ ] Hound Dog: `/locate`/jelajah Overworld lama -> tidak muncul. Spirit World -> muncul. Spawn egg & `/summon` di Overworld -> tetap berhasil.
- [ ] Muat ulang dunia: tidak ada perilaku ganda (aktifkan `debugLog`, pastikan hanya satu goal kita per mob).
- [ ] Dedicated server tanpa crash.

## Risiko & kompatibilitas
- Tensura mengganti ID entity/dimensi/modId -> tweak berhenti diam-diam (hanya WARN di log); update config.
- Mob yang mengimplementasi agresi di `aiStep`/override `setTarget` atau Brain AI (bukan GoalSelector) tidak terpengaruh langkah (a); jaring `LivingChangeTargetEvent` membantu tapi tidak menjamin. Aktifkan `debugLog` untuk melihat goal aslinya. Jika benar-benar perlu, baru pakai Mixin.
- Mob yang sudah menyerang lewat goal serangan custom tetap butuh target; tanpa target mereka idle (sesuai tujuan).
- Mod lain yang juga mengutak-atik goal mob yang sama bisa konflik (urutan event).
- `barghestDetectionRange` dibaca ulang tiap `canUse`; perubahan `aggro*` berlaku langsung.
- Biome modifier tidak bisa di-toggle lewat config; toggle `houndDogSpiritWorldOnly` hanya mematikan pengecekan kode.
