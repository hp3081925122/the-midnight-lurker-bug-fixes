package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import net.mcreator.midnightlurker.client.model.Modeldestroytexo;
import net.mcreator.midnightlurker.client.renderer.DestroytexRenderer;
import net.mcreator.midnightlurker.entity.DestroytexEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 DestroytexRenderer（MCR-37）：
 * 1. 构造完成时用缓存的预烘焙模型重建 12 个渲染层，彻底消除每帧 8 次 bakeLayer + new Model；
 * 2. 缓存默认空白贴图 ResourceLocation。
 */
@Mixin(DestroytexRenderer.class)
public abstract class DestroytexRendererClientMixin extends MobRenderer<DestroytexEntity, Modeldestroytexo<DestroytexEntity>> {
    protected DestroytexRendererClientMixin(EntityRendererProvider.Context context, Modeldestroytexo<DestroytexEntity> model, float shadowRadius) {
        super(context, model, shadowRadius);
    }

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void mlbf$replaceWithCachedLayers(EntityRendererProvider.Context context, CallbackInfo ci) {
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        ClientFixHelper.rebuildDestroytexLayers((DestroytexRenderer) (Object) this, context, this.layers);
    }

    @Inject(method = "getTextureLocation(Lnet/mcreator/midnightlurker/entity/DestroytexEntity;)Lnet/minecraft/resources/ResourceLocation;", at = @At("HEAD"), cancellable = true, remap = false)
    private void mlbf$cachedNothingTexture(DestroytexEntity entity, CallbackInfoReturnable<ResourceLocation> cir) {
        if (ClientFixHelper.isClientFixEnabled()) {
            cir.setReturnValue(ClientFixHelper.DESTROYTEX_NOTHING_TEX);
        }
    }
}
