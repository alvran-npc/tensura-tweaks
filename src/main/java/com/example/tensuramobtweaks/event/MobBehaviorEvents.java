package com.example.tensuramobtweaks.event;

import com.example.tensuramobtweaks.TensuraMobTweaks;
import com.example.tensuramobtweaks.config.TweaksConfig;
import com.example.tensuramobtweaks.goal.NeutralHurtByTargetGoal;
import com.example.tensuramobtweaks.goal.TargetRunningPlayerGoal;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Netralisasi Leech Lizard / Barghest / Hound Dog, sadar-dimensi. Server-side only.
 *
 * Empat lapis (supaya tetap bekerja walau mod asli memakai AI custom):
 *  1. EntityJoinLevelEvent  : ganti target goal dengan HurtByTarget (+ pengejaran Barghest).
 *  2. LivingChangeTargetEvent: tolak target player yang tidak sah.
 *  3. EntityTickEvent        : bersihkan target player tidak sah yang lolos (AI custom/Brain).
 *  4. LivingIncomingDamageEvent: batalkan damage tanpa provokasi (jaring terakhir).
 */
public final class MobBehaviorEvents {
    private MobBehaviorEvents() {}

    public enum Kind { LEECH_LIZARD, BARGHEST, HOUND_DOG }

    // ------------------------------------------------------------------
    // Helper
    // ------------------------------------------------------------------
    @Nullable
    public static Kind kindOf(Mob mob) {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (key == null) return null;
        if (key.equals(TweaksConfig.leechLizardId())) return Kind.LEECH_LIZARD;
        if (key.equals(TweaksConfig.barghestId())) return Kind.BARGHEST;
        if (key.equals(TweaksConfig.houndDogId())) return Kind.HOUND_DOG;
        return null;
    }

    /** Apakah mob jenis ini harus netral di dimensi tempat ia berada sekarang? */
    public static boolean isNeutralNow(Kind kind, Mob mob) {
        // Mob jinak milik player jangan disentuh.
        if (mob instanceof OwnableEntity owned && owned.getOwnerUUID() != null) return false;
        ResourceLocation dim = mob.level().dimension().location();
        return switch (kind) {
            case LEECH_LIZARD -> TweaksConfig.LEECH_LIZARD_NEUTRAL.get()
                    && TweaksConfig.inDimensions(TweaksConfig.LEECH_LIZARD_NEUTRAL_DIMS, dim);
            case BARGHEST -> TweaksConfig.BARGHEST_NEUTRAL.get()
                    && TweaksConfig.inDimensions(TweaksConfig.BARGHEST_NEUTRAL_DIMS, dim);
            case HOUND_DOG -> TweaksConfig.HOUND_DOG_NEUTRAL.get()
                    && TweaksConfig.inDimensions(TweaksConfig.HOUND_DOG_NEUTRAL_DIMS, dim);
        };
    }

    @Nullable
    public static Kind neutralKind(Mob mob) {
        Kind kind = kindOf(mob);
        return kind != null && isNeutralNow(kind, mob) ? kind : null;
    }

    private static boolean chases(Kind kind) {
        return kind == Kind.BARGHEST && TweaksConfig.BARGHEST_CHASE_RUNNING.get();
    }

    /** Apakah menargetkan/menyerang 'player' ini sah untuk mob netral tersebut? */
    public static boolean isLegitTarget(Kind kind, Mob mob, Player player) {
        // Membalas penyerang (jendela ~5 detik setelah dipukul).
        if (mob.getLastHurtByMob() == player) return true;

        // Goal pembalasan / pengejaran sedang aktif terhadap player ini.
        for (WrappedGoal w : mob.targetSelector.getAvailableGoals()) {
            if (!w.isRunning() || mob.getTarget() != player) continue;
            Goal g = w.getGoal();
            if (g instanceof NeutralHurtByTargetGoal) return true;
            if (g instanceof TargetRunningPlayerGoal && chases(kind) && !player.isShiftKeyDown()) return true;
        }

        // Pemicu awal pengejaran Barghest: player sedang sprint.
        return chases(kind) && TargetRunningPlayerGoal.isRunning(player);
    }

    // ------------------------------------------------------------------
    // 1) Goal saat entity masuk level
    // ------------------------------------------------------------------
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof Mob mob)) return;

        try {
            Kind kind = neutralKind(mob);
            if (kind != null) {
                applyNeutral(mob, kind);
            }
        } catch (RuntimeException ex) {
            TensuraMobTweaks.LOGGER.error("Gagal menerapkan tweak pada {}", mob.getType(), ex);
        }
    }

    private static void applyNeutral(Mob mob, Kind kind) {
        GoalSelector selector = mob.targetSelector;
        boolean canReplaceHurtBy = mob instanceof PathfinderMob;

        // (a) Hapus SEMUA target goal bawaan kecuali milik kita / yang di-whitelist (mis. "Owner").
        List<Goal> toRemove = new ArrayList<>();
        for (WrappedGoal wrapped : selector.getAvailableGoals()) {
            Goal g = wrapped.getGoal();
            if (g instanceof NeutralHurtByTargetGoal || g instanceof TargetRunningPlayerGoal) continue;
            if (g instanceof HurtByTargetGoal) {
                if (canReplaceHurtBy) toRemove.add(g); // diganti versi kita
                continue;
            }
            if (!isWhitelisted(g)) toRemove.add(g);
        }
        toRemove.forEach(selector::removeGoal);

        // (b) HurtByTarget milik kita (tepat satu).
        if (mob instanceof PathfinderMob pathfinder) {
            if (!hasGoal(selector, NeutralHurtByTargetGoal.class)) {
                selector.addGoal(1, new NeutralHurtByTargetGoal(pathfinder));
            }
        } else {
            TensuraMobTweaks.LOGGER.warn("{} bukan PathfinderMob; HurtByTargetGoal tidak ditambahkan.", mob.getType());
        }

        // (c) Barghest: pengejaran player yang berlari.
        if (kind == Kind.BARGHEST && !hasGoal(selector, TargetRunningPlayerGoal.class)) {
            selector.addGoal(2, new TargetRunningPlayerGoal(mob));
        }

        // (d) Lepas target player yang tidak sah.
        clearIllegitimateTarget(mob, kind);

        if (TweaksConfig.DEBUG_LOG.get()) {
            StringBuilder sb = new StringBuilder();
            selector.getAvailableGoals().forEach(w -> sb.append(w.getPriority()).append(':')
                    .append(w.getGoal().getClass().getName()).append("  "));
            TensuraMobTweaks.LOGGER.info("[debug] {} di {} -> targetSelector: {}", kind,
                    mob.level().dimension().location(), sb);
        }
    }

    private static boolean isWhitelisted(Goal goal) {
        String name = goal.getClass().getName().toLowerCase();
        for (String fragment : TweaksConfig.KEEP_TARGET_GOAL_FRAGMENTS.get()) {
            if (!fragment.isEmpty() && name.contains(fragment.toLowerCase())) return true;
        }
        return false;
    }

    private static boolean hasGoal(GoalSelector selector, Class<? extends Goal> type) {
        for (WrappedGoal w : selector.getAvailableGoals()) {
            if (type.isInstance(w.getGoal())) return true;
        }
        return false;
    }

    private static void clearIllegitimateTarget(Mob mob, Kind kind) {
        if (mob.getTarget() instanceof Player player && !isLegitTarget(kind, mob, player)) {
            mob.setTarget(null);
            mob.setAggressive(false);
            mob.getNavigation().stop();
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            if (mob instanceof NeutralMob neutral) {
                neutral.stopBeingAngry();
            }
        }
    }

    // ------------------------------------------------------------------
    // 2) Tolak target player yang tidak sah
    // ------------------------------------------------------------------
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        if (!(event.getNewAboutToBeSetTarget() instanceof Player player)) return;

        Kind kind = neutralKind(mob);
        if (kind == null) return;
        if (isLegitTarget(kind, mob, player)) return;

        event.setCanceled(true);
    }

    // ------------------------------------------------------------------
    // 3) Penyapu berkala: target player tidak sah yang lolos dari lapis 1-2
    // ------------------------------------------------------------------
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        if (mob.tickCount % 5 != 0) return;
        if (!(mob.getTarget() instanceof Player)) return; // early-out murah untuk mayoritas mob

        Kind kind = neutralKind(mob);
        if (kind != null) {
            clearIllegitimateTarget(mob, kind);
        }
    }

    // ------------------------------------------------------------------
    // 4) Jaring terakhir: damage tanpa provokasi dibatalkan
    // ------------------------------------------------------------------
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!TweaksConfig.BLOCK_UNPROVOKED_DAMAGE.get()) return;
        if (!(event.getEntity() instanceof Player player)) return;
        if (!(event.getSource().getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;

        Kind kind = neutralKind(mob);
        if (kind == null) return;
        if (isLegitTarget(kind, mob, player)) return;

        event.setCanceled(true);
    }
}
