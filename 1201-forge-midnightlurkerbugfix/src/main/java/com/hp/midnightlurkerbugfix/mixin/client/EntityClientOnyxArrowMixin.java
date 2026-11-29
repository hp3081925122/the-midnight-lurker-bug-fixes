package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.entity.OnyxArrowEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 客户端修复 OnyxArrowEntity#getItem() 返回静态单例的问题，改为返回安全副本。
 */
@Mixin(OnyxArrowEntity.class)
public abstract class EntityClientOnyxArrowMixin {
    @Inject(method = "getItem", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$copyClientItem(CallbackInfoReturnable<ItemStack> cir) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            cir.setReturnValue(OnyxArrowEntity.PROJECTILE_ITEM.copy());
        }
    }
}
