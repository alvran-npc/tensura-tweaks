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
1. **modId & versi**: buka jar Tensura dengan 7-Zip/`unzip` -> `META-INF/neoforge.mods.toml` -> salin `modId` dan `version` ke `gradle.properties` (`tensura_mod_id`, `mysticism_mod_id`, rentang versi).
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
Jar: `build/libs/tensura_mob_tweaks-1.0.0.jar` -> taruh di folder `mods/` bersama Tensura: Reincarnated dan Mysticism (server dan client).
Dev run: `./gradlew runClient` / `./gradlew runServer`.

## Perilaku yang diimplementasikan
| Mob | Overworld | Spirit World / dimensi lain |
|---|---|---|
| Leech Lizard | netral | netral (list dimensi kosong = semua) |
| Barghest | netral + mengejar player yang sprint (sneak = lepas) | perilaku asli mod |
| Hound Dog | netral | perilaku asli mod (hostile) |

Netral ditentukan per dimensi lewat `leechLizardNeutralDimensions`, `barghestNeutralDimensions`, `houndDogNeutralDimensions`.
`houndDogSpiritWorldOnly` sekarang default **false** (Hound Dog boleh ada di Overworld sebagai netral). Set true jika spawn alami harus dibatasi ke Spirit World.

## Kalau mob MASIH menyerang player (diagnosa)
1. Buka `logs/latest.log`, cari `[config] ... tidak ditemukan`. Itu berarti ID entity di config salah, dan tweak tidak jalan.
2. Di game (OP): `/tensuratweaks find lizard`, `/tensuratweaks find barghest`, `/tensuratweaks find hound` -> salin ID asli ke `config/tensura_mob_tweaks-common.toml` bagian `[ids]`, restart.
3. Dekati mob, jalankan `/tensuratweaks inspect`. Baris "dikenali addon" harus bukan TIDAK, dan "netral sekarang" harus true. Daftar `targetSelector` menunjukkan goal asli. Kirim output ini jika masih bermasalah.
4. `/tensuratweaks dims` -> ID dimensi (untuk Spirit World).
5. Mob yang spawn SEBELUM config/ID diperbaiki sudah terlanjur memakai goal lama; despawn/bunuh dulu atau pakai mob baru.

## Config (`config/tensura_mob_tweaks-common.toml`)
Toggle: `leechLizardNeutral`, `barghestNeutral`, `barghestChaseRunningPlayers`, `houndDogNeutral`, `houndDogSpiritWorldOnly`.
Dimensi: `*NeutralDimensions`. Tuning: `barghestDetectionRange`, `aggroReleaseDistance`, `aggroMemorySeconds`, `blockUnprovokedDamage`, `keepTargetGoalNameFragments`. ID override dan `debugLog`.

## Cara kerja (4 lapis)
1. `EntityJoinLevelEvent`: hapus semua target goal bawaan (kecuali whitelist "Owner"), pasang `NeutralHurtByTargetGoal` (+ `TargetRunningPlayerGoal` untuk Barghest). Anti-duplikat.
2. `LivingChangeTargetEvent`: tolak target player yang tidak sah.
3. `EntityTickEvent.Post` (tiap 5 tick): bersihkan target player tidak sah dari AI custom/Brain.
4. `LivingIncomingDamageEvent`: batalkan damage tanpa provokasi (bisa dimatikan lewat `blockUnprovokedDamage`).
Mob jinak (punya owner) tidak disentuh.

## Checklist uji in-game
- [ ] Log startup bersih dari `[config] ... tidak ditemukan`.
- [ ] Leech Lizard: dekati -> tidak menyerang; pukul -> membalas.
- [ ] Barghest Overworld: diam/jalan -> diabaikan; sprint dalam 16 blok -> mengejar; sneak -> berhenti; pukul -> membalas.
- [ ] Barghest di dimensi lain: perilaku asli.
- [ ] Hound Dog Overworld: tidak menyerang sampai dipukul. Hound Dog Spirit World: hostile seperti aslinya.
- [ ] Muat ulang dunia: tidak ada goal ganda (`debugLog`).
- [ ] Dedicated server tanpa crash.

## Risiko
- Tensura mengganti ID entity/dimensi/modId -> tweak berhenti (WARN di log).
- Titik API yang mungkin perlu disesuaikan saat compile: `LivingChangeTargetEvent`, `LivingIncomingDamageEvent`, `EntityTickEvent.Post`, `MobSpawnEvent.PositionCheck.Result`, `defineListAllowEmpty`.
- Mod lain yang mengubah goal mob yang sama bisa konflik.
- `blockUnprovokedDamage` membuat serangan mob netral tanpa efek; matikan jika tidak diinginkan.
