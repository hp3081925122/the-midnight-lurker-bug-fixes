package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.CreeperEntity;
import net.mcreator.midnightlurker.entity.SkeletonEntity;
import net.mcreator.midnightlurker.entity.ZombieEntity;
import net.mcreator.midnightlurker.procedures.FakeMobsSpawningProcedureProcedure;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 为 FakeMobsSpawningProcedureProcedure 补齐和平模式拦截与附近假怪密度上限。
 */
@Mixin(FakeMobsSpawningProcedureProcedure.class)
public abstract class FakeMobsSpawningProcedureProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$guardFakeMobsSpawn(
            LevelAccessor world, double x, double y, double z, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_SPAWN_CONDITIONS, true)) {
            return;
        }
        if (world == null || world.isClientSide() || EntityFixHelper.isPeaceful(world)) {
            ci.cancel();
            return;
        }
        int nearby = EntityFixHelper.countNearbyEntities(world, CreeperEntity.class, x, y, z, 64.0)
                + EntityFixHelper.countNearbyEntities(world, SkeletonEntity.class, x, y, z, 64.0)
                + EntityFixHelper.countNearbyEntities(world, ZombieEntity.class, x, y, z, 64.0);
        if (nearby >= EntityFixHelper.getMaxNearbySummoned()) {
            ci.cancel();
        }
    }
}
