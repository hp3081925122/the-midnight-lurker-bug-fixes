package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import net.mcreator.midnightlurker.client.screens.Jumpscare1Stage0Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare1Stage1Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare1Stage2Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare1Stage3Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare1Stage4Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare1Stage5Overlay;
import net.mcreator.midnightlurker.client.screens.Jumpscare1Stage6Overlay;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 短路 7 个 1 型跳杀 Overlay 的无效 GL 状态切换与 ShowJump1* 每帧 new File("") 垃圾分配。
 */
@Mixin(value = {
        Jumpscare1Stage0Overlay.class,
        Jumpscare1Stage1Overlay.class,
        Jumpscare1Stage2Overlay.class,
        Jumpscare1Stage3Overlay.class,
        Jumpscare1Stage4Overlay.class,
        Jumpscare1Stage5Overlay.class,
        Jumpscare1Stage6Overlay.class
}, remap = false)
public abstract class JumpscareType1OverlaysClientMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$shortCircuitJumpscare1(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || !ClientFixHelper.isJumpscareVariant(player, 0.0)) {
            ci.cancel();
        }
    }
}
