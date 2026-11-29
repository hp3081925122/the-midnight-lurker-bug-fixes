package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.procedures.MidnightLurkerNaturalEntitySpawningConditionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MidnightLurker 自然刷怪条件：补齐和平模式检查、维度/随机前置短路、限域去重并加多刷密度上限。
 */
@Mixin(MidnightLurkerNaturalEntitySpawningConditionProcedure.class)
public abstract class MidnightLurkerNaturalEntitySpawningConditionProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixSpawnCondition(
            LevelAccessor world, double x, double y, double z, CallbackInfoReturnable<Boolean> cir
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_SPAWN_CONDITIONS, true)) {
            return;
        }
        if (world == null || EntityFixHelper.isPeaceful(world)) {
            cir.setReturnValue(false);
            return;
        }
        double scanRadius = EntityFixHelper.clampScanRadius(128.0);
        if (EntityFixHelper.isOverworld(world)) {
            if (!LurkerConfigConfiguration.CAVE_SPAWNING.get() && y <= 60.0) {
                cir.setReturnValue(false);
                return;
            }
            double rate = LurkerConfigConfiguration.LURKER_SPAWN_RATE.get();
            double threshold = rate == 0.5 ? 0.98 : rate == 1.0 ? 0.9 : rate == 2.0 ? 0.8 : rate == 3.0 ? 0.6 : rate == 4.0 ? 0.4 : rate == 5.0 ? -1.0 : 2.0;
            if (threshold > 1.0 || (threshold >= 0.0 && Math.random() < threshold)) {
                cir.setReturnValue(false);
                return;
            }
            if (world.getBiome(BlockPos.containing(x, y, z)).is(new ResourceLocation("mushroom_fields"))) {
                cir.setReturnValue(false);
                return;
            }
            int nearby = EntityFixHelper.countNearbyEntities(world, MidnightLurkerEntity.class, x, y, z, scanRadius);
            boolean allow = LurkerConfigConfiguration.MULTI_SPAWNING.get()
                    ? nearby < EntityFixHelper.getMaxNearbySummoned()
                    : nearby == 0;
            cir.setReturnValue(allow);
            return;
        }
        if (EntityFixHelper.isNether(world)) {
            double rate = LurkerConfigConfiguration.NETHER_LURKER_SPAWN_RATE.get();
            double threshold = rate == 0.5 ? 0.99 : rate == 1.0 ? 0.97 : rate == 2.0 ? 0.91 : rate == 3.0 ? 0.87 : rate == 4.0 ? 0.82 : rate == 5.0 ? -1.0 : 2.0;
            if (threshold > 1.0 || (threshold >= 0.0 && Math.random() < threshold)) {
                cir.setReturnValue(false);
                return;
            }
            int nearby = EntityFixHelper.countNearbyEntities(world, MidnightLurkerEntity.class, x, y, z, scanRadius);
            cir.setReturnValue(nearby == 0);
            return;
        }
        cir.setReturnValue(false);
    }
}
