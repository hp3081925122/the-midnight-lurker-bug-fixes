package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import net.mcreator.midnightlurker.client.screens.Jumpscare2Stage0Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare2Stage1Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare2Stage2Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare2Stage3Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare2Stage4Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare2Stage5Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare2Stage6Overlay;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 短路 7 个 2 型跳杀 Overlay 的无效 GL 状态切换与 ShowJump2* 每帧 new File("") 垃圾分配。
 */
@Mixin(value = {
        Jumpscare2Stage0Overlay.class,
        Jumpscare2Stage1Overlay.class,
        Jumpscare2Stage2Overlay.class,
        Jumpscare2Stage3Overlay.class,
        Jumpscare2Stage4Overlay.class,
        Jumpscare2Stage5Overlay.class,
        Jumpscare2Stage6Overlay.class
}, remap = false)
public abstract class JumpscareType2OverlaysClientMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$shortCircuitJumpscare2(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || !ClientFixHelper.isJumpscareVariant(player, 1.0)) {
            ci.cancel();
        }
    }
}
