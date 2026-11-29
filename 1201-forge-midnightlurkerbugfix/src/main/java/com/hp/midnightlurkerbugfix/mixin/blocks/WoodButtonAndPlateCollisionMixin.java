package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.block.HowlingWillowButtonBlock;
import net.mcreator.midnightlurker.block.HowlingWillowPressurePlateBlock;
import net.mcreator.midnightlurker.block.UmbralOakButtonBlock;
import net.mcreator.midnightlurker.block.UmbralOakPressurePlateBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * MCR-09：为 4 个木质按钮与压力板补全 noCollission()，消除实体绊脚碰撞箱。
 */
@Mixin({
        UmbralOakButtonBlock.class,
        HowlingWillowButtonBlock.class,
        UmbralOakPressurePlateBlock.class,
        HowlingWillowPressurePlateBlock.class
})
public abstract class WoodButtonAndPlateCollisionMixin {
    @Redirect(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;of()Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;"
            )
    )
    private static BlockBehaviour.Properties mlbf$addNoCollision() {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of();
        if (MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_BLOCKS_MINING_AND_MAP_COLORS, true)) {
            return properties.noCollission();
        }
        return properties;
    }
}
