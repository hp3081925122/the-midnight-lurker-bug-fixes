package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.ShapeshifterPigEntity;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.MidnightLurkerFakerSpawnmainProcedure;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MidnightLurkerFakerSpawnmainProcedure：补齐和平模式与 0.5 刷怪率分支，维度与随机前置短路，消除 1000 格全图扫描。
 */
@Mixin(MidnightLurkerFakerSpawnmainProcedure.class)
public abstract class MidnightLurkerFakerSpawnmainProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixFakerSpawn(
            LevelAccessor world, double x, double y, double z, CallbackInfoReturnable<Boolean> cir
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_SPAWN_CONDITIONS, true)) {
            return;
        }
        if (world == null || EntityFixHelper.isPeaceful(world) || !EntityFixHelper.isOverworld(world)) {
            cir.setReturnValue(false);
            return;
        }
        double rate = LurkerConfigConfiguration.LURKER_SPAWN_RATE.get();
        double threshold = rate == 0.5 ? 0.98 : rate == 1.0 ? 0.9 : rate == 2.0 ? 0.8 : rate == 3.0 ? 0.6 : rate == 4.0 ? 0.4 : rate == 5.0 ? -1.0 : 2.0;
        if (threshold > 1.0 || (threshold >= 0.0 && Math.random() < threshold)) {
            cir.setReturnValue(false);
            return;
        }
        double scanRadius = EntityFixHelper.clampScanRadius(128.0);
        Player nearest = EntityFixHelper.findNearestPlayer(world, x, y, z, scanRadius, false);
        if (nearest == null) {
            cir.setReturnValue(false);
            return;
        }
        double stage = nearest.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES)
                .map(vars -> vars.InsanityStage)
                .orElse(0.0);
        if (stage != 6.0) {
            cir.setReturnValue(false);
            return;
        }
        int nearby = EntityFixHelper.countNearbyEntities(world, ShapeshifterPigEntity.class, x, y, z, scanRadius);
        boolean allow = LurkerConfigConfiguration.MULTI_SPAWNING.get()
                ? nearby < EntityFixHelper.getMaxNearbySummoned()
                : nearby == 0;
        cir.setReturnValue(allow);
    }
}
