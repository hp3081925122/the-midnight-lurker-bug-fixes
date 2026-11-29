package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.entity.SurveyorEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 移除自然刷新实体 SurveyorEntity 的强制持久化标记，允许远距离自然卸载以防锁死刷怪上限。
 */
@Mixin(SurveyorEntity.class)
public abstract class SurveyorEntityMixin {
    @Redirect(
            method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V",
            at = @At(value = "INVOKE", target = "Lnet/mcreator/midnightlurker/entity/SurveyorEntity;setPersistenceRequired()V")
    )
    private void midnightlurkerbugfix$skipForcedPersistence(SurveyorEntity self) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITY_TRACKING_AND_CATEGORIES, true)) {
            self.setPersistenceRequired();
        }
    }

    @Inject(method = "removeWhenFarAway", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$allowDespawnWhenFarAway(double distanceToClosestPlayer, CallbackInfoReturnable<Boolean> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITY_TRACKING_AND_CATEGORIES, true)) {
            cir.setReturnValue(true);
        }
    }
}
