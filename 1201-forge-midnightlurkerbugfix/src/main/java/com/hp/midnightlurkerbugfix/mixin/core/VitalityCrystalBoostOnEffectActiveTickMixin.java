package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.init.MidnightlurkerModMobEffects;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.VitalityCrystalBoostOnEffectActiveTickProcedure;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 VitalityCrystalBoostOnEffectActiveTickProcedure 每 tick 无条件刷新 200t 药水导致的
 * 每秒 20 次药水同步包与事件风暴（MCR-27）：
 * 仅在剩余时长 <= 40 tick 或需要提升水晶增幅等级时平滑续期。
 */
@Mixin(VitalityCrystalBoostOnEffectActiveTickProcedure.class)
public abstract class VitalityCrystalBoostOnEffectActiveTickMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$throttleEffectRefresh(Entity entity, CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_TPS_HOTSPOTS, true)) {
            return;
        }
        ci.cancel();
        if (entity == null || !entity.isAlive() || !(entity instanceof LivingEntity living) || living.level().isClientSide()) {
            return;
        }
        MobEffect boostEffect = MidnightlurkerModMobEffects.VITALITY_CRYSTAL_BOOST.get();
        MobEffectInstance current = living.getEffect(boostEffect);
        if (current == null) {
            return;
        }
        int targetAmplifier = entity.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES)
                .map(vars -> (int) vars.PlayerVitalityCrystalsAmount)
                .orElse(0);
        int remaining = current.getDuration();
        boolean needsDurationRefresh = remaining >= 0 && remaining <= 40;
        boolean needsAmplifierUpgrade = current.getAmplifier() < targetAmplifier;
        if (needsDurationRefresh || needsAmplifierUpgrade) {
            living.addEffect(new MobEffectInstance(boostEffect, 200, targetAmplifier, false, false));
        }
    }
}
