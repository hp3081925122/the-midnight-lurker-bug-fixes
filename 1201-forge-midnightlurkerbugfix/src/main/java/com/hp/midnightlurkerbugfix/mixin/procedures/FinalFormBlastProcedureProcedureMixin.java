package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.FinalFormBlastProcedureProcedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复最终形态 Boss 浓烟射线技能：替代 50x50 双重循环，修复盾牌冷却与破盾瞬秒漏洞。
 */
@Mixin(value = FinalFormBlastProcedureProcedure.class, remap = false)
public abstract class FinalFormBlastProcedureProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$optimizedFinalBlast(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        ProcFixHelper.executeBossBlast(world, entity, ParticleTypes.LARGE_SMOKE, 0.7, 1.5, 4.5, 0.6, false);
        ci.cancel();
    }
}
