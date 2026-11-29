package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.BlastProcedureProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 Boss 一阶段龙息射线技能：替代 50x50=5000 次全实体扫描与 2500 次发包，
 * 修复盾牌先 shrink 后 addCooldown 变空气、支持 ToolActions.SHIELD_BLOCK 与正面朝向格挡，消除破盾溢出瞬秒。
 */
@Mixin(value = BlastProcedureProcedure.class, remap = false)
public abstract class BlastProcedureProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$optimizedBlast(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        ProcFixHelper.executeBossBlast(world, entity, ParticleTypes.DRAGON_BREATH, 0.4, 0.5, 1.0, 0.7, true);
        ci.cancel();
    }
}
