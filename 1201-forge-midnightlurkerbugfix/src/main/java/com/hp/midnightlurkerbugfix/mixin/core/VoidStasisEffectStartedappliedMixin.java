package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import java.util.Comparator;
import java.util.List;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.procedures.VoidStasisEffectStartedappliedProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 VoidStasisEffectStartedappliedProcedure 中 Math.atan(|dx| / |dz|) 在 dx == 0 && dz == 0 时
 * 产生 NaN 并写入实体速度导致坐标损坏/踢线的缺陷，同时仅查询 MidnightLurkerEntity 消除无关实体扫描。
 */
@Mixin(VoidStasisEffectStartedappliedProcedure.class)
public abstract class VoidStasisEffectStartedappliedMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$safeApplyKnockback(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)) {
            return;
        }
        ci.cancel();
        if (world == null || entity == null) {
            return;
        }
        entity.getPersistentData().putDouble("StasisYaw", entity.getYRot());
        Vec3 center = new Vec3(x, y, z);
        List<MidnightLurkerEntity> lurkers = world.getEntitiesOfClass(
                MidnightLurkerEntity.class,
                new AABB(center, center).inflate(7.5),
                e -> true
        );
        if (lurkers.isEmpty()) {
            return;
        }
        lurkers.sort(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(center)));
        for (MidnightLurkerEntity lurker : lurkers) {
            double dx = entity.getX() - lurker.getX();
            double dz = entity.getZ() - lurker.getZ();
            double horizLenSq = dx * dx + dz * dz;
            double fromX = 0.0;
            double fromZ = 0.0;
            if (horizLenSq > 1.0E-12) {
                double scale = 0.4 / Math.sqrt(horizLenSq);
                fromX = dx * scale;
                fromZ = dz * scale;
            }
            Vec3 lurkerVel = lurker.getDeltaMovement();
            double vx = Double.isFinite(lurkerVel.x) ? lurkerVel.x + fromX : fromX;
            double vz = Double.isFinite(lurkerVel.z) ? lurkerVel.z + fromZ : fromZ;
            entity.setDeltaMovement(new Vec3(vx, 0.3, vz));
        }
    }
}
