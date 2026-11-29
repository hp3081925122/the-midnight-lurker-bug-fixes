package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复全部 17 个 The Midnight Lurker 实体渲染器的 112 个匿名附加层/发光层漏判 entity.isInvisible() 问题：
 * 当模组实体处于隐身状态时跳过模组自定义 RenderLayer 渲染，避免实体主体隐藏却暴露发光眼层。
 */
@Mixin(LivingEntityRenderer.class)
public abstract class ModRenderLayerInvisibleClientMixin {
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/Entity;FFFFFF)V"
            )
    )
    private void mlbf$skipModRenderLayersWhenInvisible(
            RenderLayer layer,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            Entity entity,
            float limbSwing,
            float limbSwingAmount,
            float partialTicks,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        if (ClientFixHelper.isClientFixEnabled()
                && entity != null
                && entity.isInvisible()
                && layer != null
                && layer.getClass().getName().startsWith("net.mcreator.midnightlurker.client.renderer.")) {
            return;
        }
        layer.render(poseStack, bufferSource, packedLight, entity, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
    }
}
