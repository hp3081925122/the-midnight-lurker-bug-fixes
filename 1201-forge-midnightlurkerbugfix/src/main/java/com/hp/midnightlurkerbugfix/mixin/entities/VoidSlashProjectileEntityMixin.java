package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.VoidSlashProjectileEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 VoidSlashProjectileEntity 受击前置过程绕过伤害免疫、无敌帧与已移除状态的问题（MCR-21 / MCR-16）。
 */
@Mixin(VoidSlashProjectileEntity.class)
public abstract class VoidSlashProjectileEntityMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$guardPreHurt(DamageSource damagesource, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        VoidSlashProjectileEntity self = (VoidSlashProjectileEntity) (Object) this;
        if (EntityFixHelper.shouldBlockPreHurtProcedure(self, damagesource)) {
            cir.setReturnValue(false);
        }
    }
}
