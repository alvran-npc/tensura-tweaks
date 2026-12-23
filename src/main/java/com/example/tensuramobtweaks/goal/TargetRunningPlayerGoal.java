package com.example.tensuramobtweaks.goal;

import com.example.tensuramobtweaks.config.TweaksConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

/**
 * Menargetkan player yang sprint dalam jarak deteksi (config). Player yang sneak tidak ditargetkan,
 * dan target dilepas jika player mulai sneak saat dikejar.
 *
 * Catatan: "berlari" = isSprinting(). Kecepatan gerak sisi server tidak andal, jadi tidak dipakai.
 */
public class TargetRunningPlayerGoal extends NearestAttackableTargetGoal<Player> {

    public TargetRunningPlayerGoal(Mob mob) {
        super(mob, Player.class, 10, false, false, TargetRunningPlayerGoal::isRunning);
    }

    /** Syarat player dianggap "berlari": sprint, tidak sneak, bukan creative/spectator. */
    public static boolean isRunning(LivingEntity entity) {
        return entity instanceof Player p
                && p.isSprinting()
                && !p.isShiftKeyDown()
                && !p.isSpectator()
                && !p.getAbilities().invulnerable;
    }

    @Override
    protected double getFollowDistance() {
        return TweaksConfig.BARGHEST_DETECTION_RANGE.get();
    }

    @Override
    public boolean canUse() {
        if (!TweaksConfig.BARGHEST_CHASE_RUNNING.get()) {
            return false;
        }
        // Sinkronkan jangkauan dengan config terbaru.
        this.targetConditions.range(this.getFollowDistance());
        return super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        if (!TweaksConfig.BARGHEST_CHASE_RUNNING.get()) {
            return false;
        }
        // Sneak -> lepas target (TargetGoal.stop() akan setTarget(null)).
        if (this.mob.getTarget() instanceof Player p && p.isShiftKeyDown()) {
            return false;
        }
        return super.canContinueToUse();
    }
}
