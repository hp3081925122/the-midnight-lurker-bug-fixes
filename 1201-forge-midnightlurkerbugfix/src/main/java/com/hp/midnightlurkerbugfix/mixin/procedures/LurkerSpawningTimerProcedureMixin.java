package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import javax.annotation.Nullable;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossFinalFormEntity;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.LurkerSpawningTimerProcedure;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 LurkerSpawningTimerProcedure 四大问题：
 * 1. 限制全局计时器与 Boss 过场仅在服务端主世界运行，消除多维度倍速与客户端空转；
 * 2. 抑制每刻无条件 markSyncDirty 发包风暴，仅在关键状态变化或周期同步时发包；
 * 3. 修复关闭 LURKER_VOICE_LINES 时 BossFightAnimationTimer 封顶 600 却校验 1600/1620 导致的 Boss 状态永久死锁；
 * 4. 拦截 6 处 /stopsound @a 改为仅向虚空或附近受影响玩家发送定向停音包。
 */
@Mixin(LurkerSpawningTimerProcedure.class)
public abstract class LurkerSpawningTimerProcedureMixin {
    @Inject(method = "onWorldTick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$filterWorldTick(TickEvent.LevelTickEvent event, CallbackInfo ci) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        if (event == null || event.phase != TickEvent.Phase.END || event.level == null) {
            ci.cancel();
            return;
        }
        if (event.level.isClientSide()) {
            ci.cancel();
            return;
        }
        // 非主世界维度仅独立递减该维度的局部冷却变量，不再驱动全局 MapVariables 与 Boss 过场
        if (!event.level.dimension().equals(Level.OVERWORLD)) {
            MidnightlurkerModVariables.WorldVariables worldVars = MidnightlurkerModVariables.WorldVariables.get(event.level);
            if (worldVars.EyerisCallCooldown > 0.0) {
                worldVars.EyerisCallCooldown = Math.max(0.0, worldVars.EyerisCallCooldown - 1.0);
                worldVars.setDirty();
            }
            if (worldVars.DiscipleScreechCooldown > 0.0) {
                worldVars.DiscipleScreechCooldown = Math.max(0.0, worldVars.DiscipleScreechCooldown - 1.0);
                worldVars.setDirty();
            }
            ci.cancel();
        }
    }

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/mcreator/midnightlurker/network/MidnightlurkerModVariables$MapVariables;markSyncDirty()V"
            ),
            remap = false
    )
    private static void mlbf$throttleMapSyncDirty(MidnightlurkerModVariables.MapVariables vars) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            vars.markSyncDirty();
            return;
        }
        // 仅持久化脏标记，并在 Boss 战关键帧或每 40 刻同步一次，消除 80 包/秒同步风暴
        vars.setDirty();
        int timerTick = (int) vars.LurkerCustomSpawningTimer;
        int bossTick = (int) vars.BossFightAnimationTimer;
        if (timerTick == 0 || (timerTick % 40) == 0 || (vars.MidnightLurkerBossFightActive && (bossTick % 20) == 0) || !vars.MidnightLurkerBossFightActive && bossTick == 0) {
            vars.markSyncDirty();
        }
    }

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/mcreator/midnightlurker/network/MidnightlurkerModVariables$WorldVariables;markSyncDirty()V"
            ),
            remap = false
    )
    private static void mlbf$throttleWorldSyncDirty(MidnightlurkerModVariables.WorldVariables vars) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            vars.markSyncDirty();
            return;
        }
        vars.setDirty();
        if (vars.EyerisCallCooldown <= 0.0 || vars.DiscipleScreechCooldown <= 0.0) {
            vars.markSyncDirty();
        }
    }

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/commands/Commands;performPrefixedCommand(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;)I"
            )
    )
    private static int mlbf$redirectStopsound(Commands commands, CommandSourceStack source, String command) {
        return ProcFixHelper.interceptStopsoundCommand(source, command, null, 200.0);
    }

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;)V",
            at = @At("TAIL"),
            remap = false
    )
    private static void mlbf$fixNoVoiceLinesBossDeadlock(@Nullable Event event, LevelAccessor world, CallbackInfo ci) {
        if (!ProcFixHelper.isTpsFixEnabled() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean voiceLinesEnabled = true;
        try {
            voiceLinesEnabled = Boolean.TRUE.equals(LurkerConfigConfiguration.LURKER_VOICE_LINES.get());
        } catch (Throwable ignored) {
        }
        if (voiceLinesEnabled) {
            return;
        }

        ServerLevel voidLevel = serverLevel.getServer().getLevel(ProcFixHelper.THE_VOID_KEY);
        if (voidLevel == null) {
            return;
        }
        MidnightlurkerModVariables.MapVariables mapVars = MidnightlurkerModVariables.MapVariables.get(voidLevel);
        if (!mapVars.MidnightLurkerBossFightActive || mapVars.BossFightAnimationTimer < 600.0) {
            return;
        }

        // 关闭语音时 Boss 过场封顶为 600，按原版 20 刻检测逻辑在 [600, 620) 区间判断 Boss 是否已消失并自动复位
        AABB arenaBox = new AABB(Vec3.ZERO, Vec3.ZERO).move(0.5, 65.0, 0.5).inflate(150.0);
        boolean noBoss = voidLevel.getEntitiesOfClass(MidnightLurkerBossEntity.class, arenaBox, e -> true).isEmpty()
                && voidLevel.getEntitiesOfClass(MidnightLurkerBossFinalFormEntity.class, arenaBox, e -> true).isEmpty();
        if (noBoss) {
            if (mapVars.BossFightAnimationTimer < 620.0) {
                mapVars.BossFightAnimationTimer += 1.0;
                mapVars.setDirty();
            }
            if (mapVars.BossFightAnimationTimer >= 620.0) {
                mapVars.MidnightLurkerBossFightActive = false;
                mapVars.BossFightAnimationTimer = 0.0;
                mapVars.markSyncDirty();
            }
        } else if (mapVars.BossFightAnimationTimer > 600.0) {
            mapVars.BossFightAnimationTimer = 600.0;
            mapVars.setDirty();
        }
    }
}
