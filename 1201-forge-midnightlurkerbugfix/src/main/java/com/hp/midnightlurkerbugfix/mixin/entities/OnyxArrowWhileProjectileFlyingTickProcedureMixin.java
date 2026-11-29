package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.procedures.OnyxArrowWhileProjectileFlyingTickProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 OnyxArrowWhileProjectileFlyingTickProcedure：
 * 1. 消除每 tick O(N^2) 40 格嵌套全实体扫描（MCR-32）；
 * 2. 修复无主或发射者离线时追踪失效（MCR-19）；
 * 3. 修复 dis == 0 除零 NaN 并限定仅服务端更新运动状态。
 */
@Mixin(OnyxArrowWhileProjectileFlyingTickProcedure.class)
public abstract class OnyxArrowWhileProjectileFlyingTickProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$optimizeHomingArrow(
            LevelAccessor world, double x, double y, double z, Entity entity, Entity immediatesourceentity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || immediatesourceentity == null || immediatesourceentity.isRemoved()) {
            return;
        }
        Vec3 center = new Vec3(x, y, z);
        List<LivingEntity> candidates = world.getEntitiesOfClass(
                LivingEntity.class,
                new AABB(center, center).inflate(20.0),
                e -> e.isAlive() && e != entity && e != immediatesourceentity
        );
        LivingEntity nearest = null;
        double bestDistSq = Double.MAX_VALUE;
        for (LivingEntity candidate : candidates) {
            double distSq = candidate.distanceToSqr(x, y, z);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                nearest = candidate;
            }
        }
        if (nearest == null) {
            return;
        }
        double dx = nearest.getX() - immediatesourceentity.getX();
        double dy = (nearest.getY() + nearest.getBbHeight() * 0.75) - immediatesourceentity.getY();
        double dz = nearest.getZ() - immediatesourceentity.getZ();
        double dis = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dis > 1.0E-5) {
            immediatesourceentity.setDeltaMovement(new Vec3(dx / dis, dy / dis, dz / dis));
        }
    }
}
