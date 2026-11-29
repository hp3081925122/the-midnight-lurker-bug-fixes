package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import java.util.Optional;
import net.mcreator.midnightlurker.world.features.StructureFeature;
import net.mcreator.midnightlurker.world.features.configurations.StructureFeatureConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 一次性修复 StructureFeature 及其全部 102 个子类的四重模板缺陷（MCR-52）：
 * 1. 使用全部 3 个 Mirror 枚举值（修复 random.nextInt(2) 遗漏 FRONT_BACK）；
 * 2. 对 worldGenLevel.getLevel() 与 getServer() 判空防 NPE；
 * 3. 使用 StructureTemplateManager#get 替代 getOrCreate 防止缺失模板污染空缓存；
 * 4. 在 WorldGenRegion 环境下将写入 BoundingBox 裁剪至中心 3x3 区块，防止越界写区块。
 */
@Mixin(StructureFeature.class)
public abstract class StructureFeatureMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$safePlace(
            FeaturePlaceContext<StructureFeatureConfiguration> context,
            CallbackInfoReturnable<Boolean> cir) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_STRUCTURE_FEATURE, true)) {
            return;
        }
        RandomSource random = context.random();
        WorldGenLevel worldGenLevel = context.level();
        StructureFeatureConfiguration config = context.config();

        ServerLevel serverLevel = worldGenLevel.getLevel();
        if (serverLevel == null || serverLevel.getServer() == null) {
            cir.setReturnValue(false);
            return;
        }

        StructureTemplateManager structureManager = serverLevel.getServer().getStructureManager();
        Optional<StructureTemplate> optionalTemplate = structureManager.get(config.structure());
        if (optionalTemplate.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }

        Rotation rotation = config.randomRotation() ? Rotation.getRandom(random) : Rotation.NONE;
        Mirror[] mirrors = Mirror.values();
        Mirror mirror = config.randomMirror() ? mirrors[random.nextInt(mirrors.length)] : Mirror.NONE;

        StructurePlaceSettings placeSettings = new StructurePlaceSettings()
                .setRotation(rotation)
                .setMirror(mirror)
                .setRandom(random)
                .setIgnoreEntities(false)
                .addProcessor(new BlockIgnoreProcessor(config.ignoredBlocks().stream().map(Holder::get).toList()));

        if (worldGenLevel instanceof WorldGenRegion region) {
            ChunkPos center = region.getCenter();
            int minX = (center.x - 1) << 4;
            int minZ = (center.z - 1) << 4;
            int maxX = ((center.x + 1) << 4) + 15;
            int maxZ = ((center.z + 1) << 4) + 15;
            int minY = worldGenLevel.getMinBuildHeight();
            int maxY = worldGenLevel.getMaxBuildHeight() - 1;
            placeSettings.setBoundingBox(new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ));
        }

        BlockPos placePos = context.origin().offset(
                StructureTemplate.calculateRelativePosition(placeSettings, new BlockPos(config.offset()))
        );
        boolean placed = optionalTemplate.get().placeInWorld(worldGenLevel, placePos, placePos, placeSettings, random, 2);
        cir.setReturnValue(placed);
    }
}
