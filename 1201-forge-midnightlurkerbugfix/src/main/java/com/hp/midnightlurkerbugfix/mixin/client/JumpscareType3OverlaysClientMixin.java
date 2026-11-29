package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import net.mcreator.midnightlurker.client.screens.Jumpscare3Stage0Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare3Stage1Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare3Stage2Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare3Stage3Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare3Stage4Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare3Stage5Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare3Stage6Overlay;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 短路 7 个 3 型跳杀 Overlay 的无效 GL 状态切换与 ShowJump3* 每帧 new File("") 垃圾分配。
 */
@Mixin(value = {
        Jumpscare3Stage0Overlay.class,
        Jumpscare3Stage1Overlay.class,
        Jumpscare3Stage2Overlay.class,
        Jumpscare3Stage3Overlay.class,
        Jumpscare3Stage4Overlay.class,
        Jumpscare3Stage5Overlay.class,
        Jumpscare3Stage6Overlay.class
}, remap = false)
public abstract class JumpscareType3OverlaysClientMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$shortCircuitJumpscare3(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || !ClientFixHelper.isJumpscareVariant(player, 2.0)) {
            ci.cancel();
        }
    }
}
