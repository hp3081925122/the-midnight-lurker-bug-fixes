package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.LurkerExtinguishTorchesProcedure;
import net.mcreator.midnightlurker.procedures.MidnightLurkerOnEntityTickUpdateCallerProcedure;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 MidnightLurkerOnEntityTickUpdateCallerProcedure 第 440 行残留的无条件调用
 * LurkerExtinguishTorchesProcedure.execute(...)，解决关闭火把熄灭配置后仍熄灭火把的实锤缺陷。
 */
@Mixin(value = MidnightLurkerOnEntityTickUpdateCallerProcedure.class, remap = false)
public abstract class MidnightLurkerOnEntityTickUpdateCallerProcedureMixin {
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/mcreator/midnightlurker/procedures/LurkerExtinguishTorchesProcedure;execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V",
                    ordinal = 1
            ),
            remap = false
    )
    private static void mlbf$skipDuplicateUnconditionalExtinguish(LevelAccessor world, double x, double y, double z) {
        if (!ProcFixHelper.isTorchFixEnabled()) {
            LurkerExtinguishTorchesProcedure.execute(world, x, y, z);
        }
    }
}
