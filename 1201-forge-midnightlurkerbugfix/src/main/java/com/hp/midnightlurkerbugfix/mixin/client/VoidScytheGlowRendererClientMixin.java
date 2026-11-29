package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.mcreator.midnightlurker.procedures.VoidScytheGlowRendererProcedure;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 VoidScytheGlowRendererProcedure（MCR-49 + MCR-39）：
 * 1. 跳过 AFTER_SKY 阶段空跑 GL 状态切换（原版仅在 AFTER_PARTICLES 绘制镰刀发光）；
 * 2. 回调结束立即释放静态 poseStack 与 projectionMatrix 引用，防止帧渲染对象长期滞留堆内存。
 */
@Mixin(value = VoidScytheGlowRendererProcedure.class, remap = false)
public abstract class VoidScytheGlowRendererClientMixin {
    @Shadow(remap = false)
    private static PoseStack poseStack;

    @Shadow(remap = false)
    private static Matrix4f projectionMatrix;

    @Unique
    private static boolean mlbf$cleanupRegistered;

    @Inject(method = "renderLevel", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$skipUnusedSkyStage(RenderLevelStageEvent event, CallbackInfo ci) {
        if (!mlbf$cleanupRegistered) {
            mlbf$cleanupRegistered = true;
            ClientFixHelper.registerClientCleanupHook(() -> {
                poseStack = null;
                projectionMatrix = null;
            });
        }
        if (ClientFixHelper.isClientFixEnabled()
                && (event == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES)) {
            ci.cancel();
        }
    }

    @Inject(method = "renderLevel", at = @At("TAIL"), remap = false)
    private static void mlbf$clearStaticMatrices(RenderLevelStageEvent event, CallbackInfo ci) {
        poseStack = null;
        projectionMatrix = null;
    }
}
