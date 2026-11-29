package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MCR-07：在 BlockBehaviour 构造收尾（Block 构建 StateDefinition 之前）为 26 个缺失 mapColor 的可见方块补全地图色。
 */
@Mixin(BlockBehaviour.class)
public abstract class BlockMapColorMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void mlbf$applyMissingMapColor(BlockBehaviour.Properties properties, CallbackInfo ci) {
        BlockFixHelper.applyMapColor((BlockBehaviour) (Object) this, properties);
    }
}
