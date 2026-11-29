package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import net.mcreator.midnightlurker.client.screens.ReductionOverlayOverlay;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.ReductionOverlayShowProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 ReductionOverlayOverlay：
 * 1. entity == null 时提前返回，杜绝切维/加载帧空指针崩端；
 * 2. 复用缓存 ResourceLocation 并短路无效 GL 状态切换。
 */
@Mixin(value = ReductionOverlayOverlay.class, remap = false)
public abstract class ReductionOverlayClientMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$safeRenderReductionOverlay(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        ci.cancel();
        Player player = Minecraft.getInstance().player;
        if (player == null || !ReductionOverlayShowProcedure.execute(player)) {
            return;
        }
        MidnightlurkerModVariables.PlayerVariables vars = ClientFixHelper.getPlayerVarsOrNull(player);
        if (vars == null || vars.ReductionOverlay <= 0.0) {
            return;
        }
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        ClientFixHelper.renderBlendedOverlay(
                event.getGuiGraphics(),
                ClientFixHelper.REDUCTION_OVERLAY_TEX,
                0,
                0,
                w,
                h,
                (float) vars.ReductionOverlay
        );
    }
}
