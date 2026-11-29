package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.InvisibleFootstepsEntity;
import net.mcreator.midnightlurker.procedures.InvisibleFootstepsNaturalEntitySpawningConditionProcedure;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 InvisibleFootsteps 自然刷怪条件误查 VillagerOutcastEntity 的问题，补齐和平模式与限域去重。
 */
@Mixin(InvisibleFootstepsNaturalEntitySpawningConditionProcedure.class)
public abstract class InvisibleFootstepsNaturalEntitySpawningConditionProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixFootstepsSpawn(
            LevelAccessor world, double x, double y, double z, CallbackInfoReturnable<Boolean> cir
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_SPAWN_CONDITIONS, true)) {
            return;
        }
        if (world == null || EntityFixHelper.isPeaceful(world) || !EntityFixHelper.isOverworld(world)) {
            cir.setReturnValue(false);
            return;
        }
        if (!LurkerConfigConfiguration.CAVE_SPAWNING.get() && y <= 60.0) {
            cir.setReturnValue(false);
            return;
        }
        double scanRadius = EntityFixHelper.clampScanRadius(96.0);
        cir.setReturnValue(EntityFixHelper.countNearbyEntities(world, InvisibleFootstepsEntity.class, x, y, z, scanRadius) == 0);
    }
}
