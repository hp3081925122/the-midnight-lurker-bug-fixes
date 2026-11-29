package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import javax.annotation.Nullable;
import net.mcreator.midnightlurker.procedures.PlayerEntersVoidProcedure;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 PlayerEntersVoidProcedure 进虚空时同步跑 300x300x300=2700 万格循环导致服务端 Watchdog 冻结崩服，
 * 以及返程 else-if 条件与首分支重复导致的死代码缺陷。
 */
@Mixin(value = PlayerEntersVoidProcedure.class, remap = false)
public abstract class PlayerEntersVoidProcedureMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/resources/ResourceKey;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void mlbf$safeHandleDimensionTravel(
            @Nullable Event event,
            LevelAccessor world,
            double x,
            double y,
            double z,
            ResourceKey<Level> dimension,
            Entity entity,
            CallbackInfo ci
    ) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        ProcFixHelper.handlePlayerEntersVoid(world, x, y, z, dimension, entity);
        ci.cancel();
    }
}
