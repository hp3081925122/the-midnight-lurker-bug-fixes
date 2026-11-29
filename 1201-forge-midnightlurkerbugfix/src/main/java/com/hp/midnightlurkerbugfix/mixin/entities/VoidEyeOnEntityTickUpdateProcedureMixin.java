package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.VoidEyeEntity;
import net.mcreator.midnightlurker.procedures.VoidEyeOnEntityTickUpdateProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 VoidEyeOnEntityTickUpdateProcedure：
 * 1. P0 整数除零崩服修复：保证 DATA_RandomRadiusMaxTime >= 5 并加 !world.isClientSide() 守卫；
 * 2. 限域压缩 150 格实体扫描半径；
 * 3. 合并每步 3 次完全重复的 ClipContext 射线查询，并修复 MCR-03 客户端类引用。
 */
@Mixin(VoidEyeOnEntityTickUpdateProcedure.class)
public abstract class VoidEyeOnEntityTickUpdateProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$guardVoidEyeTick(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        if (world == null || entity == null || world.isClientSide()) {
            ci.cancel();
            return;
        }
        if (entity instanceof VoidEyeEntity eye) {
            int maxTime = eye.getEntityData().get(VoidEyeEntity.DATA_RandomRadiusMaxTime);
            if (maxTime < 5) {
                eye.getEntityData().set(VoidEyeEntity.DATA_RandomRadiusMaxTime, 100);
            }
        }
    }

    @ModifyArg(
            method = "execute",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(D)Lnet/minecraft/world/phys/AABB;"),
            index = 0
    )
    private static double midnightlurkerbugfix$clampScanRadius(double radius) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return radius;
        }
        return EntityFixHelper.clampScanRadius(radius);
    }

    @Redirect(
            method = "execute",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;")
    )
    private static BlockHitResult midnightlurkerbugfix$dedupClip(Level level, ClipContext ctx) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return level.clip(ctx);
        }
        return EntityFixHelper.cachedClip(level, ctx, level.dimension().hashCode());
    }

    @Inject(method = "getEntityGameType", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$safeGameType(Entity entity, CallbackInfoReturnable<GameType> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            cir.setReturnValue(EntityFixHelper.safeGetGameType(entity));
        }
    }
}
