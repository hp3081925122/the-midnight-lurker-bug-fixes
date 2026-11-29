package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import javax.annotation.Nullable;
import net.mcreator.midnightlurker.procedures.LurkerNearCatHissProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 LurkerNearCatHissProcedure（MCR-36）：
 * 将廉价的端侧、实体类型与 dayTime % 40 == 1 校验前置到 40^3 潜伏者扫描之前，减少 97.5% 无效扫描。
 */
@Mixin(value = LurkerNearCatHissProcedure.class, remap = false)
public abstract class LurkerNearCatHissProcedureMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void mlbf$shortCircuitBeforeCatScan(
            @Nullable Event event,
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci
    ) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        if (world == null || world.isClientSide() || !(entity instanceof Cat)) {
            ci.cancel();
            return;
        }
        if ((world.dayTime() % 40L) != 1L) {
            ci.cancel();
        }
    }
}
