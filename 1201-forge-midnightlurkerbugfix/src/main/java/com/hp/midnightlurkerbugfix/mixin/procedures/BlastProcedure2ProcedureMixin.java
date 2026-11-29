package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.BlastProcedure2Procedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 Boss 一阶段浓烟射线技能：替代 50x50=5000 次全实体扫描与 2500 次发包，
 * 修正盾牌冷却与正面格挡判定，消除破盾后剩余采样点瞬秒溢出伤害。
 */
@Mixin(value = BlastProcedure2Procedure.class, remap = false)
public abstract class BlastProcedure2ProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$optimizedBlast2(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        ProcFixHelper.executeBossBlast(world, entity, ParticleTypes.LARGE_SMOKE, 0.2, 0.5, 1.0, 0.7, true);
        ci.cancel();
    }
}
