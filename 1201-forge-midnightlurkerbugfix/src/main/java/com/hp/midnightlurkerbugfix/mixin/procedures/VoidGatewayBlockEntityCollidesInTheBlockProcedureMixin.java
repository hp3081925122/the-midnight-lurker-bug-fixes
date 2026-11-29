package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.procedures.VoidGatewayBlockEntityCollidesInTheBlockProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 VoidGatewayBlockEntityCollidesInTheBlockProcedure 的 MCR-46 错发 WIN_GAME 跨维坏包、
 * 旧维度按新坐标乱传、MCR-52 空结构模板缓存污染以及非玩家实体卡传送门边缘每刻反复触发问题。
 */
@Mixin(value = VoidGatewayBlockEntityCollidesInTheBlockProcedure.class, remap = false)
public abstract class VoidGatewayBlockEntityCollidesInTheBlockProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$safeVoidGatewayCollision(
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
        ProcFixHelper.handleVoidGatewayCollision(world, x, y, z, entity);
        ci.cancel();
    }
}
