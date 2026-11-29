package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.block.HangingHowlingWillowLeavesBlock;
import net.mcreator.midnightlurker.block.HowlingWillowLeavesBlock;
import net.mcreator.midnightlurker.block.UmbralOakLeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * MCR-08：移除 3 种树叶方块构造器中错误的 requiresCorrectToolForDrops()，恢复空手与剪刀的正常树苗/树叶掉落。
 */
@Mixin({
        UmbralOakLeavesBlock.class,
        HowlingWillowLeavesBlock.class,
        HangingHowlingWillowLeavesBlock.class
})
public abstract class LeavesDropMixin {
    @Redirect(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;requiresCorrectToolForDrops()Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;"
            )
    )
    private static BlockBehaviour.Properties mlbf$removeRequiresToolForLeaves(BlockBehaviour.Properties properties) {
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_BLOCKS_MINING_AND_MAP_COLORS, true)) {
            return properties;
        }
        return properties.requiresCorrectToolForDrops();
    }
}
