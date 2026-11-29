package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.entity.VoidOnyxPickaxeProjectileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 移除 VoidOnyxPickaxeProjectileEntity 强制持久化，在超时失主后允许远距离自然卸载（MCR-14）。
 */
@Mixin(VoidOnyxPickaxeProjectileEntity.class)
public abstract class VoidOnyxPickaxeProjectileEntityMixin {
    @Redirect(
            method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V",
            at = @At(value = "INVOKE", target = "Lnet/mcreator/midnightlurker/entity/VoidOnyxPickaxeProjectileEntity;setPersistenceRequired()V")
    )
    private void midnightlurkerbugfix$skipForcedPersistence(VoidOnyxPickaxeProjectileEntity self) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITY_TRACKING_AND_CATEGORIES, true)) {
            self.setPersistenceRequired();
        }
    }

    @Inject(method = "removeWhenFarAway", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$allowTimeoutDespawn(double distanceToClosestPlayer, CallbackInfoReturnable<Boolean> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITY_TRACKING_AND_CATEGORIES, true)) {
            VoidOnyxPickaxeProjectileEntity self = (VoidOnyxPickaxeProjectileEntity) (Object) this;
            cir.setReturnValue(self.tickCount > 600);
        }
    }
}
