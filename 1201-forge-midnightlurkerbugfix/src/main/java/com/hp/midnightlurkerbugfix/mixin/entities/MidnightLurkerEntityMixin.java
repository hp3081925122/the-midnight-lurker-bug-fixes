package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.procedures.MidnightLurkerAggressiveBoundingBoxScaleProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 节流 MidnightLurkerEntity 每 tick 无条件调用的 refreshDimensions，仅在缩放比例真实变化时刷新碰撞箱。
 */
@Mixin(MidnightLurkerEntity.class)
public abstract class MidnightLurkerEntityMixin {
    @Unique
    private float midnightlurkerbugfix$lastScale = Float.NaN;

    @Redirect(
            method = "baseTick",
            at = @At(value = "INVOKE", target = "Lnet/mcreator/midnightlurker/entity/MidnightLurkerEntity;refreshDimensions()V")
    )
    private void midnightlurkerbugfix$throttleRefreshDimensions(MidnightLurkerEntity self) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            self.refreshDimensions();
            return;
        }
        if (!Float.isNaN(this.midnightlurkerbugfix$lastScale) && (self.tickCount & 3) != 0) {
            return;
        }
        float scale = (float) MidnightLurkerAggressiveBoundingBoxScaleProcedure.execute(
                self.level(), self.getX(), self.getY(), self.getZ(), self
        );
        if (Float.isNaN(this.midnightlurkerbugfix$lastScale) || Math.abs(scale - this.midnightlurkerbugfix$lastScale) > 1.0E-4F) {
            this.midnightlurkerbugfix$lastScale = scale;
            self.refreshDimensions();
        }
    }
}
