package com.hp.midnightlurkerbugfix.mixin.client;

import com.hp.midnightlurkerbugfix.helper.ClientFixHelper;
import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.Map;
import net.mcreator.midnightlurker.init.MidnightlurkerModBlocks;
import net.mcreator.midnightlurker.procedures.GloomstoneAlterItemRendererProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 GloomstoneAlterItemRendererProcedure 四重缺陷：
 * 1. camera.getEntity() 与 mc.player 判空，杜绝切维/加载帧 NPE 崩端；
 * 2. 回调结束立即置空静态 provider 并在退出世界时清理静态 data 实体缓存（MCR-49）；
 * 3. 使用节流缓存的祭坛坐标与静态缓存 ItemStack，彻底替代每帧 (2*renderDistance+1)^2 全渲染距离区块扫描；
 * 4. 非虚空维度或无祭坛时不修改 AFTER_ENTITIES 阶段的 GL 状态。
 */
@Mixin(value = GloomstoneAlterItemRendererProcedure.class, remap = false)
public abstract class GloomstoneAlterItemRendererClientMixin {
    @Shadow(remap = false)
    private static RenderLevelStageEvent provider;

    @Shadow(remap = false)
    private static Map<EntityType, Entity> data;

    @Shadow(remap = false)
    public static void renderItem(
            ItemStack itemStack,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            float roll,
            float scale,
            boolean flipping,
            boolean glowing
    ) {
    }

    @Unique
    private static boolean mlbf$cleanupRegistered;

    @Inject(method = "renderModels", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$optimizedAlterItemRender(RenderLevelStageEvent event, CallbackInfo ci) {
        if (!mlbf$cleanupRegistered) {
            mlbf$cleanupRegistered = true;
            ClientFixHelper.registerClientCleanupHook(() -> {
                provider = null;
                if (data != null) {
                    data.clear();
                }
            });
        }
        if (!ClientFixHelper.isClientFixEnabled()) {
            return;
        }
        ci.cancel();

        if (event == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Entity cameraEntity = event.getCamera() != null ? event.getCamera().getEntity() : null;
        if (level == null || cameraEntity == null || mc.player == null) {
            return;
        }
        if (!level.dimension().equals(ProcFixHelper.THE_VOID_KEY)) {
            return;
        }

        List<BlockPos> alters = ClientFixHelper.getCachedGloomstoneAlters(level, mc.player.blockPosition());
        if (alters.isEmpty()) {
            return;
        }

        boolean renderedAny = false;
        provider = event;
        try {
            long dayTime = level.dayTime();
            float fastSpin = (float) ((dayTime % 180L) * 2L);
            float slowSpin = (float) (dayTime % 360L);
            for (BlockPos pos : alters) {
                BlockState state = level.getBlockState(pos);
                if (!state.is(MidnightlurkerModBlocks.GLOOMSTONE_ALTER.get())) {
                    continue;
                }
                double px = pos.getX() + 0.5;
                double py = pos.getY();
                double pz = pos.getZ() + 0.5;

                if (mlbf$getBoolProp(state, "totem")) {
                    renderItem(ClientFixHelper.getCachedSacrificialTotem(), px, py + 2.0, pz, fastSpin, 0.0F, 0.0F, 0.7F, false, false);
                    renderedAny = true;
                }
                if (mlbf$getBoolProp(state, "tablet")) {
                    renderItem(ClientFixHelper.getCachedTablet(), px, py + 1.1, pz, slowSpin, 0.0F, 0.0F, 0.7F, false, false);
                    renderedAny = true;
                }
                if (mlbf$getBoolProp(state, "onyx")) {
                    renderItem(ClientFixHelper.getCachedVoidOnyx(), px, py + 0.5, pz, fastSpin, 0.0F, 0.0F, 0.7F, false, false);
                    renderedAny = true;
                }
            }
        } finally {
            provider = null;
            if (renderedAny) {
                RenderSystem.defaultBlendFunc();
                RenderSystem.disableBlend();
                RenderSystem.enableCull();
                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(true);
            }
        }
    }

    @Unique
    private static boolean mlbf$getBoolProp(BlockState state, String name) {
        Property<?> prop = state.getBlock().getStateDefinition().getProperty(name);
        return prop instanceof BooleanProperty bp && state.getValue(bp);
    }
}
