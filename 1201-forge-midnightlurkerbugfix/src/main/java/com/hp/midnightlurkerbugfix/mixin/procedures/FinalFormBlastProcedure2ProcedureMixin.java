package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.FinalFormBlastProcedure2Procedure;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复最终形态 Boss 龙息射线技能：替代 50x50 双重循环，修复盾牌冷却与破盾瞬秒漏洞。
 */
@Mixin(value = FinalFormBlastProcedure2Procedure.class, remap = false)
public abstract class FinalFormBlastProcedure2ProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$optimizedFinalBlast2(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        ProcFixHelper.executeBossBlast(world, entity, ParticleTypes.DRAGON_BREATH, 0.9, 1.5, 4.5, 0.6, false);
        ci.cancel();
    }
}
