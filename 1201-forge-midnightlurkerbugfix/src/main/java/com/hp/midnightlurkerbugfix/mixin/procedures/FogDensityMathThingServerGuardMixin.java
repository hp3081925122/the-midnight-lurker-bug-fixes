package com.hp.midnightlurkerbugfix.mixin.procedures;

import net.mcreator.midnightlurker.procedures.FogDensityMathThingProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 服务端侧保护 FogDensityMathThingProcedure（MCR-03）：
 * 非客户端世界立即早退，绝不触碰 Minecraft.getInstance().gameRenderer.getRenderDistance()。
 */
@Mixin(value = FogDensityMathThingProcedure.class, remap = false)
public abstract class FogDensityMathThingServerGuardMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$serverEarlyReturn(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (world == null || !world.isClientSide() || entity == null) {
            ci.cancel();
        }
    }
}
