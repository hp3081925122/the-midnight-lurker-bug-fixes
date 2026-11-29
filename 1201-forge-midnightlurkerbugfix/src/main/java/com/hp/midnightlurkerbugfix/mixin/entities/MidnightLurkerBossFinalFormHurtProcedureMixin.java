package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.procedures.MidnightLurkerBossFinalFormHurtProcedure;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MidnightLurkerBossFinalFormHurtProcedure 在玩家发起 BYPASSES_INVULNERABILITY 伤害时仍取消受击的问题（MCR-29）。
 */
@Mixin(MidnightLurkerBossFinalFormHurtProcedure.class)
public abstract class MidnightLurkerBossFinalFormHurtProcedureMixin {
    @Inject(method = "onEntityAttacked", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$allowBypassHurt(LivingAttackEvent event, CallbackInfo ci) {
        if (event != null && EntityFixHelper.bypassesInvulnerability(event.getSource())) {
            ci.cancel();
        }
    }
}
