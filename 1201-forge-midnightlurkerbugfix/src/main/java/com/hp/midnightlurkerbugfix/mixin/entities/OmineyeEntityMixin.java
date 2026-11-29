package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.entity.OmineyeEntity;
import net.mcreator.midnightlurker.procedures.OmineyeBoundingBoxScaleProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 节流 OmineyeEntity 每 tick 无条件调用的 refreshDimensions，仅在缩放比例变化时刷新碰撞箱。
 */
@Mixin(OmineyeEntity.class)
public abstract class OmineyeEntityMixin {
    @Unique
    private float midnightlurkerbugfix$lastScale = Float.NaN;

    @Redirect(
            method = "baseTick",
            at = @At(value = "INVOKE", target = "Lnet/mcreator/midnightlurker/entity/OmineyeEntity;refreshDimensions()V")
    )
    private void midnightlurkerbugfix$throttleRefreshDimensions(OmineyeEntity self) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            self.refreshDimensions();
            return;
        }
        float scale = (float) OmineyeBoundingBoxScaleProcedure.execute(self);
        if (Float.isNaN(this.midnightlurkerbugfix$lastScale) || Math.abs(scale - this.midnightlurkerbugfix$lastScale) > 1.0E-4F) {
            this.midnightlurkerbugfix$lastScale = scale;
            self.refreshDimensions();
        }
    }
}
