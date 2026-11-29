package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import net.mcreator.midnightlurker.procedures.VoidOnyxAxeBlockDestroyedWithToolProcedure;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MCR-33 / MCR-35：修复虚空玛瑙斧 3x3 连锁挖掘双端执行、跳过领地事件、破坏不可破坏方块/吞箱子及丢失附魔耐久问题。
 */
@Mixin(value = VoidOnyxAxeBlockDestroyedWithToolProcedure.class, remap = false)
public abstract class VoidOnyxAxeAreaMineMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void mlbf$safeAxeAreaMine(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        BlockFixHelper.handleVoidOnyxAreaMine(world, x, y, z, entity, BlockTags.MINEABLE_WITH_AXE);
        ci.cancel();
    }
}
