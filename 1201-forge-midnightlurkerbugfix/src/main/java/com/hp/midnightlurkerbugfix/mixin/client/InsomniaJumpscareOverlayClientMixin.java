package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import net.mcreator.midnightlurker.client.screens.InsomniaJumpscareOverlay;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.InsomniaJumpscareDisplayOverlayIngameProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 InsomniaJumpscareOverlay：
 * 1. entity == null 时提前返回，杜绝切维/断线渲染帧空指针崩端；
 * 2. 缓存贴图 ResourceLocation，消除每帧堆分配；
 * 3. 仅在条件成立时切换 GL 状态并绘制。
 */
@Mixin(value = InsomniaJumpscareOverlay.class, remap = false)
public abstract class InsomniaJumpscareOverlayClientMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$safeRenderInsomniaOverlay(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        ci.cancel();
        Player player = Minecraft.getInstance().player;
        if (player == null || !InsomniaJumpscareDisplayOverlayIngameProcedure.execute(player)) {
            return;
        }
        MidnightlurkerModVariables.PlayerVariables vars = ClientFixHelper.getPlayerVarsOrNull(player);
        if (vars == null || vars.InsomniaJumpscareTimer <= 0.0) {
            return;
        }
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        ClientFixHelper.renderBlendedOverlay(
                event.getGuiGraphics(),
                ClientFixHelper.INSOMNIA_JUMPSCARE_TEX,
                w / 2 - 313,
                h / 2 - 324,
                626,
                616,
                (float) vars.InsomniaJumpscareTimer
        );
    }
}
