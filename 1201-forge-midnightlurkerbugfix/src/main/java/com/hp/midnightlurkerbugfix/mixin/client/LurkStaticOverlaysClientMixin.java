package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import net.mcreator.midnightlurker.client.screens.LurkStatic1Overlay;
import net.mcreator.midnightlurker.client.screens.LurkStatic2Overlay;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 短路 2 个雪花噪点叠加层（LurkStatic1/2Overlay）的每帧无效 GL 状态切换。
 */
@Mixin(value = {
        LurkStatic1Overlay.class,
        LurkStatic2Overlay.class
}, remap = false)
public abstract class LurkStaticOverlaysClientMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$shortCircuitStaticOverlays(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || !ClientFixHelper.hasStaticOverlayActive(player)) {
            ci.cancel();
        }
    }
}
