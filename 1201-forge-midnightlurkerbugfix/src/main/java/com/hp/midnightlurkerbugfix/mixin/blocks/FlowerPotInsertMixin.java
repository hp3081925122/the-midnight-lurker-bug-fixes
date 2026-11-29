package com.hp.midnightlurkerbugfix.mixin.blocks;

import com.hp.midnightlurkerbugfix.helper.BlockFixHelper;
import javax.annotation.Nullable;
import net.mcreator.midnightlurker.procedures.UmbralOakSaplingPotRightClickProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MCR-12 / MCR-35：修复空花盆插入模组树苗/花草时双端 setBlock 以及按全背包扫描错扣物品的问题。
 */
@Mixin(value = UmbralOakSaplingPotRightClickProcedure.class, remap = false)
public abstract class FlowerPotInsertMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void mlbf$safeFlowerPotInsert(
            @Nullable Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        BlockFixHelper.handleFlowerPotInsert(event, world, x, y, z, entity);
        ci.cancel();
    }
}
