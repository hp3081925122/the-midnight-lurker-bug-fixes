package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import net.mcreator.midnightlurker.client.screens.DeathJumpscareOverlay;
import net.mcreator.midnightlurker.procedures.DeathJumpBackingProcProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.ScreenEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 短路 DeathJumpscareOverlay 在非死亡跳杀状态下的无效 GL 状态切换。
 */
@Mixin(value = DeathJumpscareOverlay.class, remap = false)
public abstract class DeathJumpscareOverlayClientMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$shortCircuitDeathJumpscare(ScreenEvent.Render.Post event, CallbackInfo ci) {
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        if (event == null || !(event.getScreen() instanceof DeathScreen)) {
            ci.cancel();
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || !DeathJumpBackingProcProcedure.execute(player)) {
            ci.cancel();
        }
    }
}
