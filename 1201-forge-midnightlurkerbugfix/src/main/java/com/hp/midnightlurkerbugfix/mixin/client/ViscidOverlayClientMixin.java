package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import net.mcreator.midnightlurker.client.screens.ViscidOverlayOverlay;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.ViscidOverlayEvent1Procedure;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 ViscidOverlayOverlay：
 * 1. entity == null 时提前返回，杜绝切维/加载帧空指针崩端；
 * 2. 复用缓存 ResourceLocation 并短路无效 GL 状态切换。
 */
@Mixin(value = ViscidOverlayOverlay.class, remap = false)
public abstract class ViscidOverlayClientMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$safeRenderViscidOverlay(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        ci.cancel();
        Player player = Minecraft.getInstance().player;
        if (player == null || !ViscidOverlayEvent1Procedure.execute(player)) {
            return;
        }
        MidnightlurkerModVariables.PlayerVariables vars = ClientFixHelper.getPlayerVarsOrNull(player);
        if (vars == null || vars.ViscidOverlayTime <= 0.0) {
            return;
        }
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        ClientFixHelper.renderBlendedOverlay(
                event.getGuiGraphics(),
                ClientFixHelper.VISCID_OVERLAY_TEX,
                0,
                0,
                w,
                h,
                (float) vars.ViscidOverlayTime
        );
    }
}
