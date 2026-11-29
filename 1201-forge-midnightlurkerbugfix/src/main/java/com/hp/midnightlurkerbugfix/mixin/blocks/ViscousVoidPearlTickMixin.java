package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import net.mcreator.midnightlurker.procedures.ViscousVoidPearlItemInInventoryTickProcedure;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MCR-43：修复粘稠虚空珍珠按英文显示名 "Viscous Void Pearl" 硬编码匹配导致非英文环境下失效的严重国际化缺陷。
 */
@Mixin(value = ViscousVoidPearlItemInInventoryTickProcedure.class, remap = false)
public abstract class ViscousVoidPearlTickMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void mlbf$safePearlTick(ItemStack itemstack, CallbackInfo ci) {
        BlockFixHelper.handleViscousVoidPearlTick(itemstack);
        ci.cancel();
    }
}
