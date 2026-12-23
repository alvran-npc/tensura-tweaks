package com.example.tensuramobtweaks.goal;

import com.example.tensuramobtweaks.config.TweaksConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;

/**
 * HurtByTargetGoal dengan aturan pelepasan target tambahan:
 *  - target mati / tidak valid  -> ditangani oleh TargetGoal bawaan
 *  - target terlalu jauh        -> aggroReleaseDistance
 *  - target tak terlihat lama   -> aggroMemorySeconds
 */
public class NeutralHurtByTargetGoal extends HurtByTargetGoal {

    public NeutralHurtByTargetGoal(PathfinderMob mob) {
        super(mob);
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        double release = TweaksConfig.AGGRO_RELEASE_DISTANCE.get();
        if (this.mob.distanceToSqr(target) > release * release) {
            return false;
        }
        int memoryTicks = TweaksConfig.AGGRO_MEMORY_SECONDS.get() * 20;
        boolean forgotten = this.mob.tickCount - this.mob.getLastHurtByMobTimestamp() > memoryTicks;
        if (forgotten && !this.mob.hasLineOfSight(target)) {
            return false;
        }
        return super.canContinueToUse();
    }
}
