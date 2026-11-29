package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossFinalFormEntity;
import net.mcreator.midnightlurker.procedures.MidnightLurkerBossFinalFormBoundingBoxScaleProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 节流 MidnightLurkerBossFinalFormEntity 每 tick 无条件调用的 refreshDimensions，仅在缩放比例变化时刷新碰撞箱。
 */
@Mixin(MidnightLurkerBossFinalFormEntity.class)
public abstract class MidnightLurkerBossFinalFormEntityMixin {
    @Unique
    private float midnightlurkerbugfix$lastScale = Float.NaN;

    @Redirect(
            method = "baseTick",
            at = @At(value = "INVOKE", target = "Lnet/mcreator/midnightlurker/entity/MidnightLurkerBossFinalFormEntity;refreshDimensions()V")
    )
    private void midnightlurkerbugfix$throttleRefreshDimensions(MidnightLurkerBossFinalFormEntity self) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            self.refreshDimensions();
            return;
        }
        float scale = (float) MidnightLurkerBossFinalFormBoundingBoxScaleProcedure.execute(self);
        if (Float.isNaN(this.midnightlurkerbugfix$lastScale) || Math.abs(scale - this.midnightlurkerbugfix$lastScale) > 1.0E-4F) {
            this.midnightlurkerbugfix$lastScale = scale;
            self.refreshDimensions();
        }
    }
}
