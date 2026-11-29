package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.procedures.StalkerOnEntityTickUpdateProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.function.Predicate;

/**
 * 修复 Stalker 最近实体检索包含自身导致拐角偷窥机制 100% 失效、距离除零 NaN、投掷玩家缺少速度同步与 MCR-03 问题。
 */
@Mixin(StalkerOnEntityTickUpdateProcedure.class)
public abstract class StalkerOnEntityTickUpdateProcedureMixin {
    @Inject(method = "getEntityGameType", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$safeGameType(Entity entity, CallbackInfoReturnable<GameType> cir) {
        cir.setReturnValue(EntityFixHelper.safeGetGameType(entity));
    }

    /**
     * 该过程内全部 Entity.class 与 Player.class 扫描仅针对玩家；改为直接查询范围内玩家既消除全实体遍历，又天然排除 Stalker 自身。
     */
    @SuppressWarnings("unchecked")
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
            )
    )
    private static <T extends Entity> List<T> midnightlurkerbugfix$scanPlayersOnly(LevelAccessor world, Class<T> clazz, AABB box, Predicate<? super T> filter) {
        if ((clazz == Entity.class || clazz == Player.class)
                && MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return (List<T>) EntityFixHelper.getPlayersInBounds(world, box);
        }
        return world.getEntitiesOfClass(clazz, box, filter);
    }

    /**
     * 防止目标与自身坐标重合时 sqrt 返回 0 引发除零 NaN。
     */
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/lang/Math;sqrt(D)D"
            ),
            remap = false
    )
    private static double midnightlurkerbugfix$safeSqrt(double value) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return Math.max(1.0E-5, Math.sqrt(Math.max(0.0, value)));
        }
        return Math.sqrt(value);
    }

    /**
     * 服务端投掷玩家后标记 hurtMarked，确保客户端同步击飞动量。
     */
    @Redirect(
            method = "execute",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"
            )
    )
    private static void midnightlurkerbugfix$syncPlayerVelocity(Entity target, Vec3 motion) {
        target.setDeltaMovement(motion);
        if (target instanceof Player
                && MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            target.hurtMarked = true;
        }
    }
}
