package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.entity.OnyxArrowEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 OnyxArrowEntity（MCR-18）：
 * 1. getPickupItem() 返回独立 copy() 防止污染静态单例 PROJECTILE_ITEM；
 * 2. doPostHurtEffects() 钳制 arrowCount >= 0 防止下溢为 -1；
 * 3. tick() 补齐 >200 tick 存活超时销毁，避免滞空弹射物永久泄漏。
 */
@Mixin(OnyxArrowEntity.class)
public abstract class OnyxArrowEntityMixin {
    @Inject(method = "getPickupItem", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$copyPickupItem(CallbackInfoReturnable<ItemStack> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            cir.setReturnValue(OnyxArrowEntity.PROJECTILE_ITEM.copy());
        }
    }

    @Redirect(
            method = "doPostHurtEffects",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setArrowCount(I)V")
    )
    private void midnightlurkerbugfix$clampArrowCount(LivingEntity target, int count) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            target.setArrowCount(Math.max(0, count));
        } else {
            target.setArrowCount(count);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void midnightlurkerbugfix$enforceLifetime(CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        OnyxArrowEntity self = (OnyxArrowEntity) (Object) this;
        if (!self.level().isClientSide() && self.tickCount > 200) {
            self.discard();
        }
    }
}
