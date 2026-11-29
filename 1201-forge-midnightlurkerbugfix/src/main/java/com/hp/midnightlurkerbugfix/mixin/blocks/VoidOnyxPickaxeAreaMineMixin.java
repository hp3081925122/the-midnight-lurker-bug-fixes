package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import net.mcreator.midnightlurker.procedures.VoidOnyxPickaxeBlockDestroyedWithToolProcedure;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MCR-33 / MCR-35：修复虚空玛瑙镐 3x3 连锁挖掘双端执行、跳过领地事件、破坏基岩/吞箱子及丢失时运精准/耐久问题。
 */
@Mixin(value = VoidOnyxPickaxeBlockDestroyedWithToolProcedure.class, remap = false)
public abstract class VoidOnyxPickaxeAreaMineMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void mlbf$safePickaxeAreaMine(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        BlockFixHelper.handleVoidOnyxAreaMine(world, x, y, z, entity, BlockTags.MINEABLE_WITH_PICKAXE);
        ci.cancel();
    }
}
