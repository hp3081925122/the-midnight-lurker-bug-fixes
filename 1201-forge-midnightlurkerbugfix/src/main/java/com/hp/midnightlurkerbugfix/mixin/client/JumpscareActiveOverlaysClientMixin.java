package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import net.mcreator.midnightlurker.client.screens.JumpRedFlash10Overlay;
import net.mcreator.midnightlurker.client.screens.JumpRedFlash1Overlay;
import net.mcreator.midnightlurker.client.screens.JumpRedFlash2Overlay;
import net.mcreator.midnightlurker.client.screens.JumpRedFlash3Overlay;
import net.mcreator.midnightlurker.client.screens.JumpRedFlash4Overlay;
import net.mcreator.midnightlurker.client.screens.JumpRedFlash5Overlay;
import net.mcreator.midnightlurker.client.screens.JumpRedFlash6Overlay;
import net.mcreator.midnightlurker.client.screens.JumpRedFlash7Overlay;
import net.mcreator.midnightlurker.client.screens.JumpRedFlash8Overlay;
import net.mcreator.midnightlurker.client.screens.JumpRedFlash9Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare12Stage0Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare22Stage1Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare32Stage2Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare42Stage3Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare52Stage4Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare62Stage5Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare72Stage6Overlay;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 短路 7 个 2D 跳杀 Overlay 与 10 个红闪 Overlay（共 17 个）的每帧无效 GL 状态切换，
 * 非跳杀状态下彻底跳过 RenderSystem 切换与 ShowJump2D* 每帧 new File("") 分配。
 */
@Mixin(value = {
        Jumpscare12Stage0Overlay.class,
        Jumpscare22Stage1Overlay.class,
        Jumpscare32Stage2Overlay.class,
        Jumpscare42Stage3Overlay.class,
        Jumpscare52Stage4Overlay.class,
        Jumpscare62Stage5Overlay.class,
        Jumpscare72Stage6Overlay.class,
        JumpRedFlash1Overlay.class,
        JumpRedFlash2Overlay.class,
        JumpRedFlash3Overlay.class,
        JumpRedFlash4Overlay.class,
        JumpRedFlash5Overlay.class,
        JumpRedFlash6Overlay.class,
        JumpRedFlash7Overlay.class,
        JumpRedFlash8Overlay.class,
        JumpRedFlash9Overlay.class,
        JumpRedFlash10Overlay.class
}, remap = false)
public abstract class JumpscareActiveOverlaysClientMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$shortCircuitJumpscareActive(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || !ClientFixHelper.isJumpscareActive(player)) {
            ci.cancel();
        }
    }
}
