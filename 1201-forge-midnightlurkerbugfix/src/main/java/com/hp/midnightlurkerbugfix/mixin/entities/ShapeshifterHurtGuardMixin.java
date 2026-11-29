package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.ShapeshifterChickenEntity;
import net.mcreator.midnightlurker.entity.ShapeshifterCowEntity;
import net.mcreator.midnightlurker.entity.ShapeshifterPigEntity;
import net.mcreator.midnightlurker.entity.ShapeshifterSheepEntity;
import net.mcreator.midnightlurker.entity.ShapeshifterVillagerEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 5 种伪装怪的 hurt() 前置过程绕过免疫、无敌帧与已移除状态的问题（MCR-21 / MCR-16）。
 */
@Mixin({
        ShapeshifterChickenEntity.class,
        ShapeshifterCowEntity.class,
        ShapeshifterPigEntity.class,
        ShapeshifterSheepEntity.class,
        ShapeshifterVillagerEntity.class
})
public abstract class ShapeshifterHurtGuardMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$guardShapeshifterHurt(DamageSource damagesource, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (EntityFixHelper.shouldBlockPreHurtProcedure(self, damagesource)) {
            cir.setReturnValue(false);
        }
    }
}
