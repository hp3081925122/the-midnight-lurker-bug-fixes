package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import net.mcreator.midnightlurker.procedures.InsanityStageTimerProcedure;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 客户端联机隔离 InsanityStageTimerProcedure：
 * 客户端 PlayerTickEvent 会对视野内所有远端玩家触发，过滤非本地玩家以防止远端玩家覆写本地雾效、弹出图腾动画与刷屏本地音效。
 */
@Mixin(value = InsanityStageTimerProcedure.class, remap = false)
public abstract class InsanityStageTimerClientMixin {
    @Inject(method = "onPlayerTick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$ignoreRemotePlayersOnClient(TickEvent.PlayerTickEvent event, CallbackInfo ci) {
        if (!ClientFixHelper.isMultiplayerFixEnabled()) {
            return;
        }
        if (event == null || event.player == null) {
            ci.cancel();
            return;
        }
        if (event.player.level().isClientSide() && !ClientFixHelper.isLocalPlayer(event.player)) {
            ci.cancel();
        }
    }
}
