package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import java.util.List;
import javax.annotation.Nullable;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModMobEffects;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.AggroPotionAddTickProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 AggroPotionAddTickProcedure 的三大问题：
 * 1. 仅服务端运行，避免客户端每刻空跑；
 * 2. 节流与封顶扫描半径，消除 700x700x700 全实体排序扫描；
 * 3. 彻底修正逻辑反写：仅当附近确实存在激怒态潜伏者时才为玩家按需续期 LURKER_ANGERED 效果。
 */
@Mixin(value = AggroPotionAddTickProcedure.class, remap = false)
public abstract class AggroPotionAddTickProcedureMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void mlbf$fixAggroPotionTick(
            @Nullable Event event,
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci
    ) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        ci.cancel();

        if (world == null || world.isClientSide() || !(entity instanceof LivingEntity living)) {
            return;
        }
        if (living instanceof Player player && !ProcFixHelper.shouldRunPlayerScan(player)) {
            return;
        }

        double insanityStage = living.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES)
                .map(vars -> vars.InsanityStage)
                .orElse(0.0);
        if (insanityStage != 7.0) {
            return;
        }

        double radius = ProcFixHelper.clampScanRadius(350.0);
        Vec3 center = new Vec3(x, y, z);
        AABB box = new AABB(center, center).inflate(radius);
        List<MidnightLurkerEntity> lurkers = world.getEntitiesOfClass(
                MidnightLurkerEntity.class,
                box,
                lurker -> lurker.isAlive() && Boolean.TRUE.equals(lurker.getEntityData().get(MidnightLurkerEntity.DATA_IsAggressive))
        );
        if (!lurkers.isEmpty()) {
            int duration = Math.max(30, ProcFixHelper.getScanThrottleTicks() * 3 + 10);
            int renewThreshold = Math.max(10, ProcFixHelper.getScanThrottleTicks() + 2);
            ProcFixHelper.refreshEffectIfNeeded(living, MidnightlurkerModMobEffects.LURKER_ANGERED.get(), duration, 0, renewThreshold);
        }
    }
}
