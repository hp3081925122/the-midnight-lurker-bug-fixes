package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.procedures.VoidScytheProjectileOnEntityTickUpdateProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.function.Predicate;

/**
 * 修复 VoidScytheProjectileOnEntityTickUpdateProcedure：
 * 1. P0 取模 % 0L 崩服修复：将 Math.round 上界钳制为 14L，保证 15L - rounded >= 1L；
 * 2. 修复全部 25 处 / dis 除零 NaN：保证 Math.sqrt 返回值 >= 1.0E-5；
 * 3. 将 150 格全实体扫描收窄为玩家遍历，并修复 MCR-03 客户端类引用。
 */
@Mixin(VoidScytheProjectileOnEntityTickUpdateProcedure.class)
public abstract class VoidScytheProjectileOnEntityTickUpdateProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$serverOnlyGuard(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            if (world == null || entity == null || world.isClientSide() || entity.isRemoved()) {
                ci.cancel();
            }
        }
    }

    @Redirect(
            method = "execute",
            at = @At(value = "INVOKE", target = "Ljava/lang/Math;round(D)J"),
            remap = false
    )
    private static long midnightlurkerbugfix$clampModRound(double value) {
        long rounded = Math.round(value);
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return rounded;
        }
        return Math.min(14L, rounded);
    }

    @Redirect(
            method = "execute",
            at = @At(value = "INVOKE", target = "Ljava/lang/Math;sqrt(D)D"),
            remap = false
    )
    private static double midnightlurkerbugfix$guardSafeSqrt(double value) {
        double res = Math.sqrt(Math.max(0.0, value));
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return res;
        }
        return Math.max(1.0E-5, res);
    }

    @Redirect(
            method = "execute",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;")
    )
    private static List<Entity> midnightlurkerbugfix$scanPlayersOnly(
            LevelAccessor world, Class<Entity> clazz, AABB box, Predicate<? super Entity> filter
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return world.getEntitiesOfClass(clazz, box, filter);
        }
        return EntityFixHelper.getPlayersInBounds(world, box);
    }

    @Inject(method = "getEntityGameType", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$safeGameType(Entity entity, CallbackInfoReturnable<GameType> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            cir.setReturnValue(EntityFixHelper.safeGetGameType(entity));
        }
    }
}
