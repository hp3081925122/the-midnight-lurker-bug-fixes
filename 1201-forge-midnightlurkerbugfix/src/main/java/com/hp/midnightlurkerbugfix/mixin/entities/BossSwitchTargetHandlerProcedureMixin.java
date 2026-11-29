package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossFinalFormEntity;
import net.mcreator.midnightlurker.procedures.BossSwitchTargetHandlerProcedure;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 修复 Boss 目标切换逻辑中二阶段 FinalForm 误读取一阶段 Boss 的 DATA_OldTargetUUID 的 Bug，
 * 并用直接遍历玩家列表替代每 tick 多次 150 格全实体扫描与流式排序。
 */
@Mixin(BossSwitchTargetHandlerProcedure.class)
public abstract class BossSwitchTargetHandlerProcedureMixin {
    @Unique
    private static final double MIDNIGHTLURKERBUGFIX$ARENA_RADIUS_SQ = 150.0 * 150.0;

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixBossSwitchTarget(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(entity instanceof Mob mob)) {
            return;
        }

        if (entity instanceof MidnightLurkerBossEntity boss) {
            int cooldown = boss.getEntityData().get(MidnightLurkerBossEntity.DATA_SwitchTargetCooldown);
            if (cooldown > 0) {
                boss.getEntityData().set(MidnightLurkerBossEntity.DATA_SwitchTargetCooldown, cooldown - 1);
                return;
            }
            List<Player> arenaPlayers = midnightlurkerbugfix$collectArenaPlayers(world);
            if (arenaPlayers.size() <= 1) {
                return;
            }
            int timer = boss.getEntityData().get(MidnightLurkerBossEntity.DATA_SwitchTargetTimer);
            if (timer > 0) {
                boss.getEntityData().set(MidnightLurkerBossEntity.DATA_SwitchTargetTimer, timer - 1);
                return;
            }
            boss.getEntityData().set(MidnightLurkerBossEntity.DATA_SwitchTargetTimer, Mth.nextInt(RandomSource.create(), 400, 1200));
            LivingEntity currentTarget = mob.getTarget();
            if (currentTarget == null) {
                return;
            }
            if (arenaPlayers.size() == 2) {
                for (Player candidate : arenaPlayers) {
                    if (candidate != currentTarget) {
                        boss.getEntityData().set(MidnightLurkerBossEntity.DATA_SwitchTargetCooldown, 100);
                        mob.setTarget(candidate);
                        break;
                    }
                }
            } else {
                String oldUuid = boss.getEntityData().get(MidnightLurkerBossEntity.DATA_OldTargetUUID);
                for (Player candidate : arenaPlayers) {
                    if (candidate != currentTarget && !candidate.getStringUUID().equals(oldUuid)) {
                        boss.getEntityData().set(MidnightLurkerBossEntity.DATA_SwitchTargetCooldown, 100);
                        boss.getEntityData().set(MidnightLurkerBossEntity.DATA_OldTargetUUID, candidate.getStringUUID());
                        mob.setTarget(candidate);
                        break;
                    }
                }
            }
        } else if (entity instanceof MidnightLurkerBossFinalFormEntity finalForm) {
            int cooldown = finalForm.getEntityData().get(MidnightLurkerBossFinalFormEntity.DATA_SwitchTargetCooldown);
            if (cooldown > 0) {
                finalForm.getEntityData().set(MidnightLurkerBossFinalFormEntity.DATA_SwitchTargetCooldown, cooldown - 1);
                return;
            }
            List<Player> arenaPlayers = midnightlurkerbugfix$collectArenaPlayers(world);
            if (arenaPlayers.size() <= 1) {
                return;
            }
            int timer = finalForm.getEntityData().get(MidnightLurkerBossFinalFormEntity.DATA_SwitchTargetTimer);
            if (timer > 0) {
                finalForm.getEntityData().set(MidnightLurkerBossFinalFormEntity.DATA_SwitchTargetTimer, timer - 1);
                return;
            }
            finalForm.getEntityData().set(MidnightLurkerBossFinalFormEntity.DATA_SwitchTargetTimer, Mth.nextInt(RandomSource.create(), 400, 1200));
            LivingEntity currentTarget = mob.getTarget();
            if (currentTarget == null) {
                return;
            }
            if (arenaPlayers.size() == 2) {
                for (Player candidate : arenaPlayers) {
                    if (candidate != currentTarget) {
                        finalForm.getEntityData().set(MidnightLurkerBossFinalFormEntity.DATA_SwitchTargetCooldown, 100);
                        mob.setTarget(candidate);
                        break;
                    }
                }
            } else {
                // 修正原代码误用 MidnightLurkerBossEntity 读取旧目标 UUID 的问题
                String oldUuid = finalForm.getEntityData().get(MidnightLurkerBossFinalFormEntity.DATA_OldTargetUUID);
                for (Player candidate : arenaPlayers) {
                    if (candidate != currentTarget && !candidate.getStringUUID().equals(oldUuid)) {
                        finalForm.getEntityData().set(MidnightLurkerBossFinalFormEntity.DATA_SwitchTargetCooldown, 100);
                        finalForm.getEntityData().set(MidnightLurkerBossFinalFormEntity.DATA_OldTargetUUID, candidate.getStringUUID());
                        mob.setTarget(candidate);
                        break;
                    }
                }
            }
        }
    }

    @Unique
    private static List<Player> midnightlurkerbugfix$collectArenaPlayers(LevelAccessor world) {
        List<Player> list = new ArrayList<>();
        for (Player player : world.players()) {
            if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(0.5, 65.0, 0.5) <= MIDNIGHTLURKERBUGFIX$ARENA_RADIUS_SQ) {
                list.add(player);
            }
        }
        list.sort(Comparator.comparingDouble(p -> p.distanceToSqr(0.5, 65.0, 0.5)));
        return list;
    }
}
