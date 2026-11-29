package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.procedures.AngelWingsPlayerDiesProcedure;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 AngelWingsPlayerDiesProcedure：
 * 1. 仅服务端执行并跳过已取消事件；
 * 2. 放行 BYPASSES_INVULNERABILITY（/kill 与虚空），避免假复活拖死与误烧胸甲（MCR-29）。
 */
@Mixin(AngelWingsPlayerDiesProcedure.class)
public abstract class AngelWingsPlayerDiesProcedureMixin {
    @Inject(method = "onEntityDeath", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$guardAngelWingsDeath(LivingDeathEvent event, CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        if (event == null || event.getEntity() == null || event.getEntity().level().isClientSide() || event.isCanceled()) {
            ci.cancel();
            return;
        }
        if (EntityFixHelper.bypassesInvulnerability(event.getSource())) {
            ci.cancel();
        }
    }
}
