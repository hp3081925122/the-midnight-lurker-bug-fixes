package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import net.mcreator.midnightlurker.client.screens.Insanityoverlay1Overlay;
import net.mcreator.midnightlurker.client.screens.Insanityoverlay2Overlay;
import net.mcreator.midnightlurker.client.screens.Insanityoverlay3Overlay;
import net.mcreator.midnightlurker.client.screens.Insanityoverlay4Overlay;
import net.mcreator.midnightlurker.client.screens.Insanityoverlay5Overlay;
import net.mcreator.midnightlurker.client.screens.Insanityoverlay6Overlay;
import net.mcreator.midnightlurker.client.screens.Insanityoverlay7Overlay;
import net.mcreator.midnightlurker.client.screens.Insanityoverlay8Overlay;
import net.mcreator.midnightlurker.client.screens.Insanityoverlay9Overlay;
import net.mcreator.midnightlurker.client.screens.InsanityoverlayOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 短路全部 10 个疯狂叠加层（Insanityoverlay1~9 + Insanityoverlay）的每帧无效 GL 状态切换。
 */
@Mixin(value = {
        Insanityoverlay1Overlay.class,
        Insanityoverlay2Overlay.class,
        Insanityoverlay3Overlay.class,
        Insanityoverlay4Overlay.class,
        Insanityoverlay5Overlay.class,
        Insanityoverlay6Overlay.class,
        Insanityoverlay7Overlay.class,
        Insanityoverlay8Overlay.class,
        Insanityoverlay9Overlay.class,
        InsanityoverlayOverlay.class
}, remap = false)
public abstract class InsanityOverlaysClientMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$shortCircuitInsanityOverlays(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || !ClientFixHelper.hasInsanityOverlayActive(player)) {
            ci.cancel();
        }
    }
}
