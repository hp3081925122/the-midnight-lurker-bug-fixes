package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.LurkerExtinguishTorchesProcedure;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复潜伏者永久熄灭火把过程：强制校验配置开关与 mobGriefing，
 * 对区域进行冷却节流并将 24x24x24 同步循环缩限为可配置半径且仅扫描已加载区块。
 */
@Mixin(value = LurkerExtinguishTorchesProcedure.class, remap = false)
public abstract class LurkerExtinguishTorchesProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$safeExtinguishTorches(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!ProcFixHelper.isTorchFixEnabled()) {
            return;
        }
        ProcFixHelper.executeTorchAction(world, x, y, z, true);
        ci.cancel();
    }
}
