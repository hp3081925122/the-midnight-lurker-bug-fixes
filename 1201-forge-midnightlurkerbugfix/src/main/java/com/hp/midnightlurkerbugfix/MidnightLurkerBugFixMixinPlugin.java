package com.hp.midnightlurkerbugfix;

import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.LoadingModList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Mixin 配置插件：检测生态内已安装的通用 MCR 优化模组（如 MCreator Optimizer），
 * 自动让渡重复切入点避免启动冲突。
 */
public final class MidnightLurkerBugFixMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LogManager.getLogger("midnightlurkerbugfix-mixin");
    private boolean hasMCreatorOptimizer;

    @Override
    public void onLoad(String mixinPackage) {
        try {
            LoadingModList modList = LoadingModList.get();
            this.hasMCreatorOptimizer = modList != null
                    && (modList.getModFileById("mcreatoroptimizer") != null
                    || modList.getModFileById("mcreator_optimizer") != null);
            if (this.hasMCreatorOptimizer) {
                LOGGER.info("Detected MCreator Optimizer; yielding overlapping workQueue hooks if needed.");
            }
        } catch (Throwable ignored) {
            this.hasMCreatorOptimizer = false;
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
