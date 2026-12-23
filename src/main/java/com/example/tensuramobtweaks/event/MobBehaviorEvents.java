package com.example.tensuramobtweaks.event;

import com.example.tensuramobtweaks.TensuraMobTweaks;
import com.example.tensuramobtweaks.config.TweaksConfig;
import com.example.tensuramobtweaks.goal.NeutralHurtByTargetGoal;
import com.example.tensuramobtweaks.goal.TargetRunningPlayerGoal;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

import java.util.ArrayList;
import java.util.List;

/** Mengubah Leech Lizard & Barghest menjadi netral. Server-side only. */
public final class MobBehaviorEvents {
    private MobBehaviorEvents() {}

    // ------------------------------------------------------------------
    // 1) Modifikasi goal saat entity masuk level
    // ------------------------------------------------------------------
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof Mob mob)) return;

        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (key == null) return;

        try {
            if (TweaksConfig.LEECH_LIZARD_NEUTRAL.get() && key.equals(TweaksConfig.leechLizardId())) {
                applyNeutral(mob, false);
            } else if (TweaksConfig.BARGHEST_NEUTRAL.get() && key.equals(TweaksConfig.barghestId())) {
                applyNeutral(mob, true);
            }
        } catch (RuntimeException ex) {
            // Jangan pernah crash server hanya karena tweak gagal.
            TensuraMobTweaks.LOGGER.error("Gagal menerapkan tweak pada {}", key, ex);
        }
    }

    private static void applyNeutral(Mob mob, boolean barghest) {
        GoalSelector selector = mob.targetSelector;

        // (a) Buang goal target agresif. Dikumpulkan dulu supaya tidak memodifikasi set saat iterasi.
        boolean canReplaceHurtBy = mob instanceof PathfinderMob;
        List<Goal> toRemove = new ArrayList<>();
        for (WrappedGoal wrapped : selector.getAvailableGoals()) {
            Goal g = wrapped.getGoal();
            if (g instanceof NearestAttackableTargetGoal<?> && !(g instanceof TargetRunningPlayerGoal)) {
                toRemove.add(g);
            } else if (canReplaceHurtBy && g instanceof HurtByTargetGoal && !(g instanceof NeutralHurtByTargetGoal)) {
                toRemove.add(g);
            }
        }
        toRemove.forEach(selector::removeGoal);

        // (b) Pastikan tepat satu HurtByTarget milik kita (anti-duplikat saat entity di-load ulang).
        if (mob instanceof PathfinderMob pathfinder) {
            if (!hasGoal(selector, NeutralHurtByTargetGoal.class)) {
                selector.addGoal(1, new NeutralHurtByTargetGoal(pathfinder));
            }
        } else {
            TensuraMobTweaks.LOGGER.warn("{} bukan PathfinderMob; HurtByTargetGoal tidak ditambahkan.", mob.getType());
        }

        // (c) Barghest: pengejaran player yang berlari.
        if (barghest && !hasGoal(selector, TargetRunningPlayerGoal.class)) {
            selector.addGoal(2, new TargetRunningPlayerGoal(mob));
        }

        // (d) Lepas target player yang bukan penyerang.
        if (mob.getTarget() instanceof Player p && !isRetaliation(mob, p)) {
            mob.setTarget(null);
        }

        if (TweaksConfig.DEBUG_LOG.get()) {
            StringBuilder sb = new StringBuilder();
            selector.getAvailableGoals().forEach(w -> sb.append(w.getPriority()).append(':')
                    .append(w.getGoal().getClass().getName()).append("  "));
            TensuraMobTweaks.LOGGER.info("[debug] targetSelector {} -> {}", mob.getType(), sb);
        }
    }

    private static boolean hasGoal(GoalSelector selector, Class<? extends Goal> type) {
        for (WrappedGoal w : selector.getAvailableGoals()) {
            if (type.isInstance(w.getGoal())) return true;
        }
        return false;
    }

    private static boolean isRetaliation(Mob mob, LivingEntity attacker) {
        return attacker != null && attacker == mob.getLastHurtByMob();
    }

    // ------------------------------------------------------------------
    // 2) Jaring pengaman: blokir targeting player proaktif dari kode custom Tensura
    //    (mis. goal buatan sendiri / override aiStep yang tidak terhapus di langkah 1).
    // ------------------------------------------------------------------
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        if (!(event.getNewAboutToBeSetTarget() instanceof Player player)) return;

        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        boolean leech = TweaksConfig.LEECH_LIZARD_NEUTRAL.get() && key.equals(TweaksConfig.leechLizardId());
        boolean barghest = TweaksConfig.BARGHEST_NEUTRAL.get() && key.equals(TweaksConfig.barghestId());
        if (!leech && !barghest) return;

        if (mob.getTarget() == player) return;                 // lanjutan target yang sudah sah
        if (isRetaliation(mob, player)) return;                // membalas penyerang
        if (barghest && TweaksConfig.BARGHEST_CHASE_RUNNING.get()
                && TargetRunningPlayerGoal.isRunning(player)) return; // mekanik pengejaran

        event.setCanceled(true);
    }
}
