package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModEntities;
import net.mcreator.midnightlurker.init.MidnightlurkerModItems;
import net.mcreator.midnightlurker.init.MidnightlurkerModMobEffects;
import net.mcreator.midnightlurker.init.MidnightlurkerModParticleTypes;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.MidnightLurkerDisappearProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复潜伏者消失过程的两处严重缺陷：
 * 1) 修复 != AIR || != WATER 永真式导致虚空裂隙在空中/水中生成；
 * 2) 将全服 /stopsound @a 替换为仅对附近玩家定向停音，并消除 50 格全实体扫描。
 */
@Mixin(MidnightLurkerDisappearProcedure.class)
public abstract class MidnightLurkerDisappearProcedureMixin {
    @Unique
    private static final ResourceLocation MIDNIGHTLURKERBUGFIX$DISAPPEAR_SOUND =
            new ResourceLocation("midnightlurker", "entity.midnight_lurker.disappear");
    @Unique
    private static final ResourceLocation MIDNIGHTLURKERBUGFIX$CHASE_OLD_1 =
            new ResourceLocation("midnightlurker", "lurkerchase");
    @Unique
    private static final ResourceLocation MIDNIGHTLURKERBUGFIX$CHASE_OLD_2 =
            new ResourceLocation("midnightlurker", "lurkerchase2");
    @Unique
    private static final ResourceLocation MIDNIGHTLURKERBUGFIX$CHASE_NEW_1 =
            new ResourceLocation("midnightlurker", "music.lurker_chase");
    @Unique
    private static final ResourceLocation MIDNIGHTLURKERBUGFIX$CHASE_NEW_2 =
            new ResourceLocation("midnightlurker", "music.lurker_chase_extended");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixDisappear(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(entity instanceof MidnightLurkerEntity lurker)) {
            return;
        }

        int despawnTime = lurker.getEntityData().get(MidnightLurkerEntity.DATA_DespawnTime);
        if (despawnTime > 0 && despawnTime < 14) {
            if (despawnTime == 5) {
                if (Math.random() > 0.7 && world instanceof ServerLevel serverLevel) {
                    SimpleParticleType gateEye = MidnightlurkerModParticleTypes.GATE_EYE.get();
                    serverLevel.sendParticles(gateEye, x, y + 1.25, z, Mth.nextInt(RandomSource.create(), 7, 16), 0.3, 0.8, 0.3, 0.1);
                }
                EntityFixHelper.playSoundAt(world, x, y + 0.5, z, MIDNIGHTLURKERBUGFIX$DISAPPEAR_SOUND, SoundSource.NEUTRAL, 1.0F, 1.0F);

                boolean hasDied = Boolean.TRUE.equals(lurker.getEntityData().get(MidnightLurkerEntity.DATA_HasDied));
                int ai = lurker.getEntityData().get(MidnightLurkerEntity.DATA_AI);
                if (!hasDied) {
                    // 修正原代码 != AIR || != WATER 永真 Bug：必须脚下为非空气/非水且脚部非水才生成裂隙
                    BlockState belowState = world.getBlockState(BlockPos.containing(x, y - 1.0, z));
                    BlockState atState = world.getBlockState(BlockPos.containing(x, y, z));
                    if (ai == 8
                            && !belowState.isAir()
                            && belowState.getBlock() != Blocks.WATER
                            && atState.getBlock() != Blocks.WATER
                            && world instanceof ServerLevel serverLevel) {
                        Entity gateway = MidnightlurkerModEntities.VOID_GATEWAY.get().spawn(
                                serverLevel, BlockPos.containing(lurker.getX(), lurker.getY(), lurker.getZ()), MobSpawnType.MOB_SUMMONED);
                        if (gateway != null) {
                            gateway.setYRot(world.getRandom().nextFloat() * 360.0F);
                        }
                    }

                    if ((ai == 3 || ai == 11 || ai == 12) && Math.random() > 0.7) {
                        Player nearest = EntityFixHelper.findNearestPlayer(world, x, y, z, 11.5, false);
                        if (nearest != null) {
                            nearest.addEffect(new MobEffectInstance(MidnightlurkerModMobEffects.STATIC_EFFECT.get(), 46, 0, false, false));
                        }
                    }
                } else {
                    if (Math.random() > 0.8 && world instanceof ServerLevel serverLevel) {
                        ItemEntity item = new ItemEntity(
                                serverLevel,
                                x + Mth.nextDouble(RandomSource.create(), -0.3, 0.3),
                                y + Mth.nextDouble(RandomSource.create(), 0.0, 0.1),
                                z + Mth.nextDouble(RandomSource.create(), -0.3, 0.3),
                                new ItemStack(MidnightlurkerModItems.WARPER_SAC.get())
                        );
                        item.setPickUpDelay(10);
                        serverLevel.addFreshEntity(item);
                    }
                    if (world instanceof ServerLevel serverLevel) {
                        for (int i = 0; i < 18; i++) {
                            if (Math.random() > 0.6) {
                                ItemEntity shard = new ItemEntity(
                                        serverLevel,
                                        x + Mth.nextDouble(RandomSource.create(), -0.3, 0.3),
                                        y + Mth.nextDouble(RandomSource.create(), 0.0, 0.1),
                                        z + Mth.nextDouble(RandomSource.create(), -0.3, 0.3),
                                        new ItemStack(MidnightlurkerModItems.DARK_SPINAL_SHARD.get())
                                );
                                shard.setPickUpDelay(10);
                                serverLevel.addFreshEntity(shard);
                            }
                        }
                    }

                    if (lurker.getEntityData().get(MidnightLurkerEntity.DATA_HasBeenHitByPlayer) > 0) {
                        boolean isAggressive = Boolean.TRUE.equals(lurker.getEntityData().get(MidnightLurkerEntity.DATA_IsAggressive));
                        if (isAggressive) {
                            // 仅对 64 格内玩家定向停止追逐音乐，避免多人联机误切全服音效
                            EntityFixHelper.stopSoundForNearbyPlayers(world, x, y, z, 64.0, MIDNIGHTLURKERBUGFIX$CHASE_OLD_1, null);
                            EntityFixHelper.stopSoundForNearbyPlayers(world, x, y, z, 64.0, MIDNIGHTLURKERBUGFIX$CHASE_OLD_2, null);
                            EntityFixHelper.stopSoundForNearbyPlayers(world, x, y, z, 64.0, MIDNIGHTLURKERBUGFIX$CHASE_NEW_1, null);
                            EntityFixHelper.stopSoundForNearbyPlayers(world, x, y, z, 64.0, MIDNIGHTLURKERBUGFIX$CHASE_NEW_2, null);

                            for (Player player : world.players()) {
                                if (!player.isAlive() || player.distanceToSqr(x, y, z) > 50.0 * 50.0) {
                                    continue;
                                }
                                MidnightlurkerModVariables.PlayerVariables vars = player.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES)
                                        .orElseGet(MidnightlurkerModVariables.PlayerVariables::new);
                                if (vars.InsanityStage == 7.0) {
                                    player.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES).ifPresent(cap -> {
                                        cap.InsanityStage = 0.0;
                                        cap.InsanityTimer = 0.0;
                                        cap.InsanityAktive = 0.0;
                                        cap.markSyncDirty();
                                    });
                                    MidnightlurkerModVariables.WorldVariables worldVars = MidnightlurkerModVariables.WorldVariables.get(world);
                                    worldVars.midnightlurkerinsanityactive = 0.0;
                                    worldVars.midnighthealthboost = 0.0;
                                    worldVars.markSyncDirty();
                                }
                            }
                        }

                        MidnightlurkerModVariables.WorldVariables worldVars = MidnightlurkerModVariables.WorldVariables.get(world);
                        if (worldVars.midnightlurkerinsanityactive > 0.0) {
                            worldVars.midnightlurkerinsanityactive = 0.0;
                            worldVars.markSyncDirty();
                        }
                        if (worldVars.midnighthealthboost < 5.0) {
                            worldVars.midnighthealthboost++;
                            worldVars.markSyncDirty();
                        }

                        if (ai == 7) {
                            for (Player player : world.players()) {
                                if (!player.isAlive() || player.distanceToSqr(x, y, z) > 50.0 * 50.0) {
                                    continue;
                                }
                                MidnightlurkerModVariables.PlayerVariables vars = player.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES)
                                        .orElseGet(MidnightlurkerModVariables.PlayerVariables::new);
                                if (vars.InsanityAktive > 0.0) {
                                    player.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES).ifPresent(cap -> {
                                        cap.InsanityAktive = 0.0;
                                        cap.markSyncDirty();
                                    });
                                }
                            }
                        }
                    }
                }
            }

            despawnTime++;
            lurker.getEntityData().set(MidnightLurkerEntity.DATA_DespawnTime, despawnTime);
        }

        if (despawnTime >= 14) {
            lurker.discard();
        }
    }
}
