package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.OmineyeEntity;
import net.mcreator.midnightlurker.procedures.OmineyeOnEntityTickUpdateProcedure;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 修复 OmineyeOnEntityTickUpdateProcedure：
 * 1. P0 NPE 修复：在 isAggressive() 后必须判 getTarget() != null 再解引用坐标；
 * 2. 改用瞬时 AttributeModifier 替代每 tick 双端 setBaseValue 覆写移速；
 * 3. 用 ServerLevel#sendParticles 替代每 tick Brigadier /particle 命令。
 */
@Mixin(OmineyeOnEntityTickUpdateProcedure.class)
public abstract class OmineyeOnEntityTickUpdateProcedureMixin {
    @Unique
    private static final UUID OMINEYE_IMMOBILIZE_UUID = UUID.fromString("8a9e41d2-6b7c-4f21-9c12-104e2a000001");
    @Unique
    private static final UUID OMINEYE_WATER_SPEED_UUID = UUID.fromString("8a9e41d2-6b7c-4f21-9c12-104e2a000002");
    @Unique
    private static final ResourceLocation SOUND_EMERGE = new ResourceLocation("entity.warden.emerge");
    @Unique
    private static final ResourceLocation SOUND_DIG = new ResourceLocation("entity.warden.dig");
    @Unique
    private static final ResourceLocation SOUND_AMBIENT = new ResourceLocation("midnightlurker", "entity.omineye.ambient");
    @Unique
    private static final ResourceLocation SOUND_ROAR = new ResourceLocation("midnightlurker", "entity.omineye.roar");
    @Unique
    private static final ResourceLocation SOUND_SCAN = new ResourceLocation("midnightlurker", "entity.omineye.scan");
    @Unique
    private static final ResourceLocation SOUND_FLASH = new ResourceLocation("midnightlurker", "entity.omineye.flash");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixOmineyeTick(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (world == null || !(entity instanceof OmineyeEntity omineye) || world.isClientSide()) {
            return;
        }

        int flowerCalls = omineye.getEntityData().get(OmineyeEntity.DATA_NearestFlowerCallsTimer);
        if (flowerCalls > 0 && flowerCalls < 35) {
            omineye.getEntityData().set(OmineyeEntity.DATA_NearestFlowerCallsTimer, flowerCalls + 1);
            flowerCalls++;
        }
        Vec3 vel = omineye.getDeltaMovement();
        if (flowerCalls >= 35 && vel.x > -0.1 && vel.x < 0.1 && vel.z > -0.1 && vel.z < 0.1) {
            omineye.getEntityData().set(OmineyeEntity.DATA_NearestFlowerCallsTimer, 0);
            if (omineye.getEntityData().get(OmineyeEntity.DATA_EyesSeeTimer) < 437) {
                omineye.getEntityData().set(OmineyeEntity.DATA_EyesSeeTimer, 437);
            }
        }

        int attackAnim = omineye.getEntityData().get(OmineyeEntity.DATA_AttackAnimTime);
        if (attackAnim > 0) {
            omineye.getEntityData().set(OmineyeEntity.DATA_AttackAnimTime, attackAnim - 1);
        }

        int checkTargets = omineye.getEntityData().get(OmineyeEntity.DATA_CheckForTargetsTimer);
        if (checkTargets > 0) {
            omineye.getEntityData().set(OmineyeEntity.DATA_CheckForTargetsTimer, checkTargets - 1);
        }

        int emergeTimer = omineye.getEntityData().get(OmineyeEntity.DATA_EmergeTimer);
        if (emergeTimer > 0) {
            if (emergeTimer > 40) {
                EntityFixHelper.sendBlockParticles(world, world.getBlockState(BlockPos.containing(x, y - 1.0, z)), x, y, z, 1, 0.5, 0.0, 0.5, 1.0);
            }
            if (emergeTimer == 135) {
                EntityFixHelper.playSoundAt(world, x, y + 1.5, z, SOUND_EMERGE, SoundSource.HOSTILE, 1.5F, 1.0F);
            }
            omineye.getEntityData().set(OmineyeEntity.DATA_EmergeTimer, emergeTimer - 1);
            emergeTimer--;
        }

        int digTimer = omineye.getEntityData().get(OmineyeEntity.DATA_DigTimer);
        if (digTimer > 1) {
            if (digTimer < 75) {
                EntityFixHelper.sendBlockParticles(world, world.getBlockState(BlockPos.containing(x, y - 1.0, z)), x, y, z, 1, 0.5, 0.0, 0.5, 1.0);
            }
            omineye.getEntityData().set(OmineyeEntity.DATA_DigTimer, digTimer - 1);
            digTimer--;
        }
        if (digTimer == 1) {
            omineye.discard();
            return;
        }

        if (omineye.isAggressive()) {
            if (world instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SMOKE, x, y + 1.3, z, 1, 0.5, 1.0, 0.5, 0.0);
            }
            int roarTimer = omineye.getEntityData().get(OmineyeEntity.DATA_RoarTimer);
            if (roarTimer < 84) {
                if (roarTimer == 1) {
                    EntityFixHelper.playSoundAt(world, x, y + 1.5, z, SOUND_AMBIENT, SoundSource.HOSTILE, 1.5F, 0.8F);
                }
                if (roarTimer == 26) {
                    EntityFixHelper.playSoundAt(world, x, y + 1.5, z, SOUND_ROAR, SoundSource.HOSTILE, 1.5F, 1.0F);
                }
                omineye.getEntityData().set(OmineyeEntity.DATA_RoarTimer, roarTimer + 1);
                LivingEntity target = omineye.getTarget();
                if (target != null && target.isAlive()) {
                    omineye.lookAt(
                            EntityAnchorArgument.Anchor.EYES,
                            new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.75, target.getZ())
                    );
                }
            }
            if (omineye.getEntityData().get(OmineyeEntity.DATA_EyesSeeTimer) > 0) {
                omineye.getEntityData().set(OmineyeEntity.DATA_EyesSeeTimer, 0);
            }
            if (omineye.getEntityData().get(OmineyeEntity.DATA_Opacity_omineye_eyes) != 40) {
                omineye.getEntityData().set(OmineyeEntity.DATA_Opacity_omineye_eyes, 40);
            }
            if (omineye.getEntityData().get(OmineyeEntity.DATA_TimeSinceSeenPlayer) != 0) {
                omineye.getEntityData().set(OmineyeEntity.DATA_TimeSinceSeenPlayer, 0);
            }
        } else if (digTimer == 0) {
            int timeSinceSeen = omineye.getEntityData().get(OmineyeEntity.DATA_TimeSinceSeenPlayer);
            if (timeSinceSeen < 1801) {
                timeSinceSeen++;
                omineye.getEntityData().set(OmineyeEntity.DATA_TimeSinceSeenPlayer, timeSinceSeen);
            }
            int eyesSee = omineye.getEntityData().get(OmineyeEntity.DATA_EyesSeeTimer);
            if (timeSinceSeen >= 1800 && eyesSee < 435) {
                omineye.getEntityData().set(OmineyeEntity.DATA_DigTimer, 90);
                digTimer = 90;
                EntityFixHelper.playSoundAt(world, x, y + 1.5, z, SOUND_DIG, SoundSource.HOSTILE, 1.5F, 1.0F);
            }
            int opacity = omineye.getEntityData().get(OmineyeEntity.DATA_Opacity_omineye_eyes);
            if (opacity > 0) {
                omineye.getEntityData().set(OmineyeEntity.DATA_Opacity_omineye_eyes, opacity - 1);
            }
            if (omineye.getEntityData().get(OmineyeEntity.DATA_RoarTimer) > 0) {
                omineye.getEntityData().set(OmineyeEntity.DATA_RoarTimer, 0);
            }
            if (eyesSee < 610) {
                if (eyesSee == 438) {
                    EntityFixHelper.playSoundAt(world, x, y + 1.5, z, SOUND_SCAN, SoundSource.HOSTILE, 1.5F, 1.0F);
                } else if (eyesSee == 585) {
                    EntityFixHelper.playSoundAt(world, x, y + 1.5, z, SOUND_FLASH, SoundSource.HOSTILE, 1.5F, 1.0F);
                } else if (eyesSee == 588) {
                    if (omineye.getEntityData().get(OmineyeEntity.DATA_Opacity_omineye_eyes) != 40) {
                        omineye.getEntityData().set(OmineyeEntity.DATA_Opacity_omineye_eyes, 40);
                    }
                    if (omineye.getEntityData().get(OmineyeEntity.DATA_CheckForTargetsTimer) != 25) {
                        omineye.getEntityData().set(OmineyeEntity.DATA_CheckForTargetsTimer, 25);
                    }
                }
                eyesSee++;
                omineye.getEntityData().set(OmineyeEntity.DATA_EyesSeeTimer, eyesSee);
            }
            if (eyesSee >= 610) {
                omineye.getEntityData().set(OmineyeEntity.DATA_EyesSeeTimer, 0);
            }
        }

        if (omineye.isPassenger()) {
            omineye.stopRiding();
        }

        // 用瞬时 AttributeModifier 替代 setBaseValue，防止覆写整合包或 KubeJS 基础移速
        AttributeInstance speedAttr = omineye.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            int roarNow = omineye.getEntityData().get(OmineyeEntity.DATA_RoarTimer);
            boolean immobilized = digTimer != 0 || emergeTimer != 0 || (roarNow != 0 && roarNow < 84);
            if (immobilized) {
                if (speedAttr.getModifier(OMINEYE_IMMOBILIZE_UUID) == null) {
                    speedAttr.addTransientModifier(new AttributeModifier(
                            OMINEYE_IMMOBILIZE_UUID, "omineye_immobilized", -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL
                    ));
                }
                if (speedAttr.getModifier(OMINEYE_WATER_SPEED_UUID) != null) {
                    speedAttr.removeModifier(OMINEYE_WATER_SPEED_UUID);
                }
            } else {
                if (speedAttr.getModifier(OMINEYE_IMMOBILIZE_UUID) != null) {
                    speedAttr.removeModifier(OMINEYE_IMMOBILIZE_UUID);
                }
                if (omineye.isInWaterOrBubble()) {
                    if (speedAttr.getModifier(OMINEYE_WATER_SPEED_UUID) == null) {
                        speedAttr.addTransientModifier(new AttributeModifier(
                                OMINEYE_WATER_SPEED_UUID, "omineye_water_speed", 0.5, AttributeModifier.Operation.MULTIPLY_BASE
                        ));
                    }
                } else if (speedAttr.getModifier(OMINEYE_WATER_SPEED_UUID) != null) {
                    speedAttr.removeModifier(OMINEYE_WATER_SPEED_UUID);
                }
            }
        }
    }
}
