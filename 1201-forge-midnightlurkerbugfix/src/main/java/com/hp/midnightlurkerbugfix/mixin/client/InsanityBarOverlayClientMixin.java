package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.mcreator.midnightlurker.client.screens.InsanityBarStage1OverlayOverlay;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.InsanityBarHasInsanityPotionProcedure;
import net.mcreator.midnightlurker.procedures.InsanityShowProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.ScreenEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化 InsanityBarStage1OverlayOverlay（MCR-39 + MCR-36）：
 * 1. 未开启 Insanity Bar 配置或非背包界面时提前短路，避免空切 GL 状态；
 * 2. 直接单次读取玩家能力与 MapVariables 渲染对应阶段条，彻底消除 10 个 HUD 条件类每帧 new File("") / new JsonObject() 的垃圾分配。
 */
@Mixin(value = InsanityBarStage1OverlayOverlay.class, remap = false)
public abstract class InsanityBarOverlayClientMixin {
    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$optimizedInsanityBarOverlay(ScreenEvent.Render.Post event, CallbackInfo ci) {
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        ci.cancel();
        if (event == null || !(event.getScreen() instanceof InventoryScreen)) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || player.level() == null || !InsanityShowProcedure.execute()) {
            return;
        }

        MidnightlurkerModVariables.PlayerVariables vars = ClientFixHelper.getPlayerVarsOrNull(player);
        int stage = vars != null ? (int) vars.InsanityStage : -1;
        boolean defeated = MidnightlurkerModVariables.MapVariables.get(player.level()).MidnightLurkerDefeated;

        int w = event.getScreen().width;
        int h = event.getScreen().height;
        GuiGraphics gg = event.getGuiGraphics();

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO
        );
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        gg.blit(defeated ? ClientFixHelper.INSANITY_EYE_CLOSED : ClientFixHelper.INSANITY_EYE_OPEN,
                w / 2 - 8, h / 2 - 120, 0.0F, 0.0F, 16, 16, 16, 16);

        if (stage >= 0 && stage < ClientFixHelper.INSANITY_STAGE_BARS.length) {
            gg.blit(ClientFixHelper.INSANITY_STAGE_BARS[stage],
                    w / 2 - 40, h / 2 - 113, 0.0F, 0.0F, 80, 16, 80, 16);
        }

        if (InsanityBarHasInsanityPotionProcedure.execute(player)) {
            gg.blit(ClientFixHelper.INSANITY_STAGE_CHARGE,
                    w / 2 - 40, h / 2 - 113, 0.0F, 0.0F, 80, 16, 80, 16);
        }

        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
