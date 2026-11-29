package com.hp.midnightlurkerbugfix.helper;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixMod;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import net.mcreator.midnightlurker.client.model.Modeldestroytex;
import net.mcreator.midnightlurker.client.model.Modeldestroytexo;
import net.mcreator.midnightlurker.client.model.Modeldestroytext;
import net.mcreator.midnightlurker.client.renderer.DestroytexRenderer;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.DestroytexEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModBlocks;
import net.mcreator.midnightlurker.init.MidnightlurkerModItems;
import net.mcreator.midnightlurker.init.MidnightlurkerModMobEffects;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.DestroytexDisplay1Procedure;
import net.mcreator.midnightlurker.procedures.DestroytexDisplay2Procedure;
import net.mcreator.midnightlurker.procedures.DestroytexDisplay3Procedure;
import net.mcreator.midnightlurker.procedures.DestroytexDisplay4Procedure;
import net.mcreator.midnightlurker.procedures.DestroytexModelDisplay10Procedure;
import net.mcreator.midnightlurker.procedures.DestroytexModelDisplay11Procedure;
import net.mcreator.midnightlurker.procedures.DestroytexModelDisplay12Procedure;
import net.mcreator.midnightlurker.procedures.DestroytexModelDisplay5Procedure;
import net.mcreator.midnightlurker.procedures.DestroytexModelDisplay6Procedure;
import net.mcreator.midnightlurker.procedures.DestroytexModelDisplay7Procedure;
import net.mcreator.midnightlurker.procedures.DestroytexModelDisplay8Procedure;
import net.mcreator.midnightlurker.procedures.DestroytexModelDisplay9Procedure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;

/**
 * 客户端专用修复辅助类。
 * 仅允许由 mixin/client/ 包下的客户端 Mixin 调用，严禁任何服务端类或通用类引用本类。
 */
public final class ClientFixHelper {
    public static final ResourceLocation INSOMNIA_JUMPSCARE_TEX =
            new ResourceLocation("midnightlurker", "textures/screens/insomnia_jumpscare.png");
    public static final ResourceLocation REDUCTION_OVERLAY_TEX =
            new ResourceLocation("midnightlurker", "textures/screens/reducevignette10.png");
    public static final ResourceLocation VISCID_OVERLAY_TEX =
            new ResourceLocation("midnightlurker", "textures/screens/viscid_overlay1.png");
    public static final ResourceLocation DESTROYTEX_NOTHING_TEX =
            new ResourceLocation("midnightlurker", "textures/entities/nothing.png");
    public static final ResourceLocation SCYTHE_GLOW_TEX =
            new ResourceLocation("midnightlurker", "textures/entities/scythe_glow.png");
    public static final ResourceLocation SURVEYOR_SHADER =
            new ResourceLocation("midnightlurker", "shaders/surveyorjitter.json");
    public static final ResourceLocation VOID_SHADER =
            new ResourceLocation("midnightlurker", "shaders/voiddimefts.json");

    public static final ResourceLocation INSANITY_EYE_CLOSED =
            new ResourceLocation("midnightlurker", "textures/screens/insanitystageeyeclosed.png");
    public static final ResourceLocation INSANITY_EYE_OPEN =
            new ResourceLocation("midnightlurker", "textures/screens/insanitystageeye.png");
    public static final ResourceLocation INSANITY_STAGE_CHARGE =
            new ResourceLocation("midnightlurker", "textures/screens/insanitystagecharge.png");
    public static final ResourceLocation[] INSANITY_STAGE_BARS = new ResourceLocation[]{
            new ResourceLocation("midnightlurker", "textures/screens/insanitystage0.png"),
            new ResourceLocation("midnightlurker", "textures/screens/insanitystage1.png"),
            new ResourceLocation("midnightlurker", "textures/screens/insanitystage2.png"),
            new ResourceLocation("midnightlurker", "textures/screens/insanitystage3.png"),
            new ResourceLocation("midnightlurker", "textures/screens/insanitystage4.png"),
            new ResourceLocation("midnightlurker", "textures/screens/insanitystage5.png"),
            new ResourceLocation("midnightlurker", "textures/screens/insanitystage6.png"),
            new ResourceLocation("midnightlurker", "textures/screens/insanitystage7.png")
    };

    private static final List<Runnable> CLIENT_CLEANUP_HOOKS = new CopyOnWriteArrayList<>();

    // 祭坛渲染缓存：避免每帧全渲染距离扫描全部区块与重复构造 ItemStack
    private static List<BlockPos> cachedAlterPositions = Collections.emptyList();
    private static long lastAlterScanTick = Long.MIN_VALUE;
    private static ClientLevel lastAlterLevel = null;
    private static ItemStack cachedSacrificialTotem;
    private static ItemStack cachedTablet;
    private static ItemStack cachedVoidOnyx;

    // 制作人员背景 VBO 上次窗口尺寸缓存，仅在窗口尺寸变化时重建 GPU 缓冲区
    private static int lastCreditsWidth = -1;
    private static int lastCreditsHeight = -1;

    static {
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> runClientCleanupHooks());
        MinecraftForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel() != null && event.getLevel().isClientSide()) {
                runClientCleanupHooks();
            }
        });
        MidnightLurkerBugFixMod.registerServerStopHook(ClientFixHelper::runClientCleanupHooks);
    }

    private ClientFixHelper() {
    }

    public static boolean isClientFixEnabled() {
        return MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CLIENT_RENDERING_AND_LEAKS, true);
    }

    public static boolean isMultiplayerFixEnabled() {
        return MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_MULTIPLAYER_STOPSOUND_AND_SHADER, true);
    }

    /**
     * 注册客户端退出存档或卸载客户端世界时的静态引用清理回调。
     */
    public static void registerClientCleanupHook(Runnable hook) {
        if (hook != null) {
            CLIENT_CLEANUP_HOOKS.add(hook);
        }
    }

    public static void runClientCleanupHooks() {
        cachedAlterPositions = Collections.emptyList();
        lastAlterScanTick = Long.MIN_VALUE;
        lastAlterLevel = null;
        lastCreditsWidth = -1;
        lastCreditsHeight = -1;
        for (Runnable hook : CLIENT_CLEANUP_HOOKS) {
            try {
                hook.run();
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * 判断给定实体是否为当前客户端本地玩家，隔离联机远端玩家事件串扰。
     */
    public static boolean isLocalPlayer(Entity entity) {
        if (entity == null) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        return mc != null && entity == mc.player;
    }

    /**
     * 读取玩家能力变量（无能力时返回 null，避免每帧构造新 PlayerVariables）。
     */
    public static MidnightlurkerModVariables.PlayerVariables getPlayerVarsOrNull(Entity entity) {
        if (entity == null) {
            return null;
        }
        return entity.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES).orElse(null);
    }

    public static boolean isJumpscareActive(Player player) {
        MidnightlurkerModVariables.PlayerVariables vars = getPlayerVarsOrNull(player);
        return vars != null && vars.JumpscareActive == 1.0;
    }

    public static boolean isJumpscareVariant(Player player, double randomVariant) {
        MidnightlurkerModVariables.PlayerVariables vars = getPlayerVarsOrNull(player);
        return vars != null && vars.JumpscareActive == 1.0 && vars.JumpscareRandom == randomVariant;
    }

    public static boolean hasInsanityOverlayActive(Player player) {
        if (player == null || !player.hasEffect(MidnightlurkerModMobEffects.INSANITY.get())) {
            return false;
        }
        MidnightlurkerModVariables.PlayerVariables vars = getPlayerVarsOrNull(player);
        return vars != null && vars.InsanityOverlayTime >= 1.0 && vars.InsanityOverlayTime <= 10.0;
    }

    public static boolean hasStaticOverlayActive(Player player) {
        if (player == null || !player.hasEffect(MidnightlurkerModMobEffects.STATIC_EFFECT.get())) {
            return false;
        }
        MidnightlurkerModVariables.PlayerVariables vars = getPlayerVarsOrNull(player);
        return vars != null && vars.StaticRender > 0.0 && vars.StaticRender <= 10.0;
    }

    /**
     * 带空安全与缓存贴图的叠加层绘制方法，消除空玩家 NPE、每帧 new ResourceLocation 与无效 GL 切换。
     */
    public static void renderBlendedOverlay(
            GuiGraphics guiGraphics,
            ResourceLocation texture,
            int x,
            int y,
            int width,
            int height,
            float alpha
    ) {
        if (alpha <= 0.001F) {
            return;
        }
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
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, Math.min(1.0F, alpha));
        guiGraphics.blit(texture, x, y, 0.0F, 0.0F, width, height, width, height);
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /**
     * 客户端本地玩家专用虚空/观测者后处理着色器管理，消除多人互相覆盖重建 PostChain 风暴。
     */
    public static void updateVoidShaderForLocalPlayer(Entity entity) {
        if (!isLocalPlayer(entity)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        GameRenderer renderer = mc.gameRenderer;
        if (renderer == null) {
            return;
        }
        boolean shaderEnabled = true;
        try {
            shaderEnabled = Boolean.TRUE.equals(LurkerConfigConfiguration.VOID_CHROMATIC_SHADER.get());
        } catch (Throwable ignored) {
        }

        MidnightlurkerModVariables.PlayerVariables vars = getPlayerVarsOrNull(entity);
        boolean surveyorObserving = vars != null && vars.SurveyerObservingYou > 0.0;
        boolean inVoid = entity.level().dimension().equals(ProcFixHelper.THE_VOID_KEY);

        PostChain current = renderer.currentEffect();
        String currentName = current != null ? current.getName() : null;

        if (surveyorObserving && shaderEnabled) {
            if (currentName == null || VOID_SHADER.toString().equals(currentName)) {
                renderer.loadEffect(SURVEYOR_SHADER);
            }
        } else if (!surveyorObserving && inVoid && shaderEnabled) {
            if (currentName == null || SURVEYOR_SHADER.toString().equals(currentName)) {
                renderer.loadEffect(VOID_SHADER);
            }
        } else if (VOID_SHADER.toString().equals(currentName) || SURVEYOR_SHADER.toString().equals(currentName)) {
            renderer.shutdownEffect();
        }
    }

    /**
     * 获取节流缓存的虚空祭坛方块坐标列表，取代每帧全渲染距离 (2R+1)^2 区块暴力扫描。
     */
    public static List<BlockPos> getCachedGloomstoneAlters(ClientLevel level, BlockPos playerPos) {
        if (level == null || playerPos == null) {
            return Collections.emptyList();
        }
        long now = level.getGameTime();
        if (level == lastAlterLevel && (now - lastAlterScanTick) < 20L && now >= lastAlterScanTick) {
            return cachedAlterPositions;
        }
        lastAlterLevel = level;
        lastAlterScanTick = now;

        Block alterBlock = MidnightlurkerModBlocks.GLOOMSTONE_ALTER.get();
        List<BlockPos> found = new ArrayList<>(4);
        int centerChunkX = SectionPos.blockToSectionCoord(playerPos.getX());
        int centerChunkZ = SectionPos.blockToSectionCoord(playerPos.getZ());
        int scanRadius = Math.min(4, Minecraft.getInstance().options.getEffectiveRenderDistance());

        for (int dz = -scanRadius; dz <= scanRadius; dz++) {
            for (int dx = -scanRadius; dx <= scanRadius; dx++) {
                scanChunkForAlter(level, centerChunkX + dx, centerChunkZ + dz, alterBlock, found);
            }
        }
        // 若玩家离原点较远但原点区块已加载，额外检查 (0, 0) 祭坛区块
        if (Math.abs(centerChunkX) > scanRadius || Math.abs(centerChunkZ) > scanRadius) {
            scanChunkForAlter(level, 0, 0, alterBlock, found);
        }
        cachedAlterPositions = found.isEmpty() ? Collections.emptyList() : found;
        return cachedAlterPositions;
    }

    private static void scanChunkForAlter(ClientLevel level, int chunkX, int chunkZ, Block alterBlock, List<BlockPos> out) {
        if (!level.hasChunk(chunkX, chunkZ)) {
            return;
        }
        LevelChunk chunk = level.getChunk(chunkX, chunkZ);
        for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
            BlockState state = entry.getValue().getBlockState();
            if (state.is(alterBlock)) {
                out.add(entry.getKey().immutable());
            }
        }
    }

    public static ItemStack getCachedSacrificialTotem() {
        if (cachedSacrificialTotem == null) {
            cachedSacrificialTotem = new ItemStack(MidnightlurkerModItems.SACRIFICIAL_TOTEM.get());
        }
        return cachedSacrificialTotem;
    }

    public static ItemStack getCachedTablet() {
        if (cachedTablet == null) {
            cachedTablet = new ItemStack(MidnightlurkerModItems.INSCRIBED_GLOOMSTONE_TABLET.get());
        }
        return cachedTablet;
    }

    public static ItemStack getCachedVoidOnyx() {
        if (cachedVoidOnyx == null) {
            cachedVoidOnyx = new ItemStack(MidnightlurkerModItems.VOID_ONYX.get());
        }
        return cachedVoidOnyx;
    }

    /**
     * 判断制作人员界面窗口尺寸是否发生变化，避免每帧销毁并重建 GPU VertexBuffer。
     */
    public static boolean shouldRebuildCreditsVbo() {
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        if (w != lastCreditsWidth || h != lastCreditsHeight) {
            lastCreditsWidth = w;
            lastCreditsHeight = h;
            return true;
        }
        return false;
    }

    /**
     * 客户端本地播放图腾激活特效，仅对本地玩家生效。
     */
    public static void displayTotemActivationForLocalPlayer(Entity entity, ItemStack stack) {
        if (isLocalPlayer(entity) && stack != null && !stack.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.gameRenderer != null) {
                mc.gameRenderer.displayItemActivation(stack);
            }
        }
    }

    /**
     * 重建 DestroytexRenderer 的 12 个渲染层：
     * 在构造时一次性预烘焙并缓存 Modeldestroytext 与 Modeldestroytex，彻底消除每帧 8 次 bakeLayer + new Model（MCR-37）。
     */
    public static void rebuildDestroytexLayers(
            DestroytexRenderer renderer,
            EntityRendererProvider.Context context,
            List<RenderLayer<DestroytexEntity, Modeldestroytexo<DestroytexEntity>>> layers
    ) {
        if (renderer == null || context == null || layers == null) {
            return;
        }
        ResourceLocation tex1 = new ResourceLocation("midnightlurker", "textures/entities/destroytex1.png");
        ResourceLocation tex2 = new ResourceLocation("midnightlurker", "textures/entities/destroytex2.png");
        ResourceLocation tex3 = new ResourceLocation("midnightlurker", "textures/entities/destroytex3.png");
        ResourceLocation tex4 = new ResourceLocation("midnightlurker", "textures/entities/destroytex4.png");

        Modeldestroytext<DestroytexEntity> cachedTextModel = new Modeldestroytext<>(context.bakeLayer(Modeldestroytext.LAYER_LOCATION));
        Modeldestroytex<DestroytexEntity> cachedTexModel = new Modeldestroytex<>(context.bakeLayer(Modeldestroytex.LAYER_LOCATION));

        layers.clear();
        layers.add(new CachedDestroytexLayer(renderer, tex1, null, DestroytexDisplay1Procedure::execute));
        layers.add(new CachedDestroytexLayer(renderer, tex2, null, DestroytexDisplay2Procedure::execute));
        layers.add(new CachedDestroytexLayer(renderer, tex3, null, DestroytexDisplay3Procedure::execute));
        layers.add(new CachedDestroytexLayer(renderer, tex4, null, DestroytexDisplay4Procedure::execute));

        layers.add(new CachedDestroytexLayer(renderer, tex1, cachedTextModel, DestroytexModelDisplay5Procedure::execute));
        layers.add(new CachedDestroytexLayer(renderer, tex2, cachedTextModel, DestroytexModelDisplay6Procedure::execute));
        layers.add(new CachedDestroytexLayer(renderer, tex3, cachedTextModel, DestroytexModelDisplay7Procedure::execute));
        layers.add(new CachedDestroytexLayer(renderer, tex4, cachedTextModel, DestroytexModelDisplay8Procedure::execute));

        layers.add(new CachedDestroytexLayer(renderer, tex1, cachedTexModel, DestroytexModelDisplay9Procedure::execute));
        layers.add(new CachedDestroytexLayer(renderer, tex2, cachedTexModel, DestroytexModelDisplay10Procedure::execute));
        layers.add(new CachedDestroytexLayer(renderer, tex3, cachedTexModel, DestroytexModelDisplay11Procedure::execute));
        layers.add(new CachedDestroytexLayer(renderer, tex4, cachedTexModel, DestroytexModelDisplay12Procedure::execute));
    }

    @FunctionalInterface
    private interface DestroytexCondition {
        boolean test(net.minecraft.world.level.LevelAccessor world, double x, double y, double z, Entity entity);
    }

    private static final class CachedDestroytexLayer extends RenderLayer<DestroytexEntity, Modeldestroytexo<DestroytexEntity>> {
        private final ResourceLocation texture;
        private final EntityModel<DestroytexEntity> cachedModel;
        private final DestroytexCondition condition;

        private CachedDestroytexLayer(
                DestroytexRenderer parent,
                ResourceLocation texture,
                EntityModel<DestroytexEntity> cachedModel,
                DestroytexCondition condition
        ) {
            super(parent);
            this.texture = texture;
            this.cachedModel = cachedModel;
            this.condition = condition;
        }

        @Override
        public void render(
                PoseStack poseStack,
                MultiBufferSource bufferSource,
                int light,
                DestroytexEntity entity,
                float limbSwing,
                float limbSwingAmount,
                float partialTicks,
                float ageInTicks,
                float netHeadYaw,
                float headPitch
        ) {
            if (entity.isInvisible()) {
                return;
            }
            if (!condition.test(entity.level(), entity.getX(), entity.getY(), entity.getZ(), entity)) {
                return;
            }
            VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(this.texture));
            if (this.cachedModel == null) {
                this.getParentModel().renderToBuffer(poseStack, consumer, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            } else {
                this.getParentModel().copyPropertiesTo(this.cachedModel);
                this.cachedModel.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTicks);
                this.cachedModel.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
                this.cachedModel.renderToBuffer(poseStack, consumer, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            }
        }
    }
}
