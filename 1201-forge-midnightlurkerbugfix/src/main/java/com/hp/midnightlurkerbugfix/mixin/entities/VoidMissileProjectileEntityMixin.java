package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.VoidMissileProjectileEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 VoidMissileProjectileEntity：
 * 1. 移除强制持久化并允许远距离自然卸载（MCR-14）；
 * 2. 受击前置过程前校验存活、无敌帧与伤害免疫（MCR-21 / MCR-16）。
 */
@Mixin(VoidMissileProjectileEntity.class)
public abstract class VoidMissileProjectileEntityMixin {
    @Redirect(
            method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V",
            at = @At(value = "INVOKE", target = "Lnet/mcreator/midnightlurker/entity/VoidMissileProjectileEntity;setPersistenceRequired()V")
    )
    private void midnightlurkerbugfix$skipForcedPersistence(VoidMissileProjectileEntity self) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITY_TRACKING_AND_CATEGORIES, true)) {
            self.setPersistenceRequired();
        }
    }

    @Inject(method = "removeWhenFarAway", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$allowDespawn(double distanceToClosestPlayer, CallbackInfoReturnable<Boolean> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITY_TRACKING_AND_CATEGORIES, true)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$guardPreHurt(DamageSource damagesource, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        VoidMissileProjectileEntity self = (VoidMissileProjectileEntity) (Object) this;
        if (EntityFixHelper.shouldBlockPreHurtProcedure(self, damagesource)) {
            cir.setReturnValue(false);
        }
    }
}
