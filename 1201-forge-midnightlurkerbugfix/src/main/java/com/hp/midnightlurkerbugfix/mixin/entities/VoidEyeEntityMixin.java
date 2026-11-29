package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.entity.VoidEyeEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 VoidEyeEntity 的 DATA_RandomRadiusMaxTime 默认值 0，防止未走 finalizeSpawn 时在 tick 中触发 0 / (0 / 5) 整数除零崩服。
 */
@Mixin(VoidEyeEntity.class)
public abstract class VoidEyeEntityMixin {
    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void midnightlurkerbugfix$initSafeRadiusMaxTime(CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        VoidEyeEntity self = (VoidEyeEntity) (Object) this;
        if (self.getEntityData().get(VoidEyeEntity.DATA_RandomRadiusMaxTime) < 5) {
            self.getEntityData().set(VoidEyeEntity.DATA_RandomRadiusMaxTime, 100);
        }
    }
}
