package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.VoidOnyxPickaxeProjectileEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModItems;
import net.mcreator.midnightlurker.network.MidnightlurkerModVariables;
import net.mcreator.midnightlurker.procedures.VoidOnyxPickaxeProjectileOnEntityTickUpdateProcedure;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * 修复 VoidOnyxPickaxeProjectileOnEntityTickUpdateProcedure：
 * 1. P0 取模 % 0L 崩服修复：钳制取模除数 >= 1L；
 * 2. 彻底消除 4500 格全维度 Entity.class 排序扫描，改用 ServerLevel#players() O(在线人数) 定位主人；
 * 3. 修复 dis == 0 除零 NaN、补齐不可破坏方块/容器保护、归还后清空缓存栈与服务端守卫。
 */
@Mixin(VoidOnyxPickaxeProjectileOnEntityTickUpdateProcedure.class)
public abstract class VoidOnyxPickaxeProjectileOnEntityTickUpdateProcedureMixin {
    @Unique
    private static final ResourceLocation SOUND_HIT = new ResourceLocation("midnightlurker", "entity.lurker_scythe_projectile.hit");
    @Unique
    private static final ResourceLocation SOUND_SPIN = new ResourceLocation("midnightlurker", "entity.lurker_scythe_projectile.spin");
    @Unique
    private static final ResourceLocation SOUND_DEATH = new ResourceLocation("midnightlurker", "entity.lurker_projectile.death");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$fixPickaxeProjectileTick(
            LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci
    ) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof VoidOnyxPickaxeProjectileEntity proj) || proj.isRemoved()) {
            return;
        }

        int returnTimer = proj.getEntityData().get(VoidOnyxPickaxeProjectileEntity.DATA_ReturnTimer);
        String ownerName = proj.getEntityData().get(VoidOnyxPickaxeProjectileEntity.DATA_Owner);
        ServerPlayer owner = midnightlurkerbugfix$findOwnerPlayer(serverLevel, ownerName);

        if (returnTimer < 220) {
            returnTimer++;
            proj.getEntityData().set(VoidOnyxPickaxeProjectileEntity.DATA_ReturnTimer, returnTimer);
        } else {
            if (owner != null) {
                midnightlurkerbugfix$returnToOwner(serverLevel, proj, owner, x, y, z);
                return;
            }
            // 主人离线或跨维超过超时上限则安全清理，避免永久滞留
            if (proj.tickCount > 600) {
                proj.discard();
                return;
            }
        }

        int hitCooldown = proj.getEntityData().get(VoidOnyxPickaxeProjectileEntity.DATA_HitCooldown);
        if (returnTimer < 70) {
            float yaw = proj.getEntityData().get(VoidOnyxPickaxeProjectileEntity.DATA_Yaw);
            float pitch = proj.getEntityData().get(VoidOnyxPickaxeProjectileEntity.DATA_Pitch);
            proj.setYRot(yaw);
            proj.setXRot(pitch);
            proj.setYBodyRot(yaw);
            proj.setYHeadRot(yaw);
            proj.yRotO = yaw;
            proj.xRotO = pitch;
            proj.yBodyRotO = yaw;
            proj.yHeadRotO = yaw;

            Vec3 look = proj.getLookAngle();
            proj.setDeltaMovement(new Vec3(look.x / 2.7, look.y / 2.7, look.z / 2.7));

            if (hitCooldown == 0 && returnTimer > 10) {
                if (midnightlurkerbugfix$tryHitEntity(serverLevel, proj, ownerName, x, y, z, true)) {
                    hitCooldown = 10;
                    returnTimer = 70;
                }
                BlockPos aheadPos = BlockPos.containing(x + look.x / 2.7, y + look.y / 2.7, z + look.z / 2.7);
                if (!serverLevel.isEmptyBlock(aheadPos) && proj.getEntityData().get(VoidOnyxPickaxeProjectileEntity.DATA_BlocksHit) == 0) {
                    BlockState aheadState = serverLevel.getBlockState(aheadPos);
                    if (aheadState.is(BlockTags.MINEABLE_WITH_PICKAXE)
                            && MidnightlurkerModItems.VOID_ONYX_PICKAXE.get().isCorrectToolForDrops(aheadState)
                            && EntityFixHelper.canSafelyBreakBlock(serverLevel, aheadPos)) {
                        ResourceLocation blockKey = ForgeRegistries.BLOCKS.getKey(aheadState.getBlock());
                        if (blockKey != null) {
                            proj.getEntityData().set(VoidOnyxPickaxeProjectileEntity.DATA_StoredBlock, blockKey.toString());
                        }
                        serverLevel.destroyBlock(aheadPos, false);
                    } else if (!aheadState.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                        serverLevel.levelEvent(2001, aheadPos, Block.getId(aheadState));
                    }
                    EntityFixHelper.playSoundAt(serverLevel, x, y + proj.getBbHeight() * 0.5, z, SOUND_HIT, SoundSource.NEUTRAL, 1.0F, 0.5F);
                    if (returnTimer < 70) {
                        returnTimer = 70;
                        proj.getEntityData().set(VoidOnyxPickaxeProjectileEntity.DATA_ReturnTimer, 70);
                    }
                    hitCooldown = 10;
                    proj.getEntityData().set(VoidOnyxPickaxeProjectileEntity.DATA_HitCooldown, 10);
                    proj.getEntityData().set(
                            VoidOnyxPickaxeProjectileEntity.DATA_BlocksHit,
                            proj.getEntityData().get(VoidOnyxPickaxeProjectileEntity.DATA_BlocksHit) + 1
                    );
                }
            }
        } else {
            if (hitCooldown == 0 && returnTimer > 10) {
                if (midnightlurkerbugfix$tryHitEntity(serverLevel, proj, ownerName, x, y, z, false)) {
                    hitCooldown = 10;
                }
            }
            if (owner != null && owner.distanceToSqr(x, y, z) <= 1600.0) {
                double targetY = owner.getY() + owner.getBbHeight() * 0.75;
                double dx = owner.getX() - proj.getX();
                double dy = targetY - proj.getY();
                double dz = owner.getZ() - proj.getZ();
                double dis = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (dis > 1.0E-5) {
                    proj.setDeltaMovement(new Vec3(dx / dis, dy / dis, dz / dis));
                }
                proj.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(owner.getX(), targetY, owner.getZ()));
                if (owner.distanceToSqr(proj) <= 2.25) {
                    midnightlurkerbugfix$returnToOwner(serverLevel, proj, owner, x, y, z);
                    return;
                }
            }
        }

        // 修复 P0 取模 % 0L 崩服：保证除数严格 >= 1L
        Vec3 vel = proj.getDeltaMovement();
        long rawDiv = 15L - Math.round((vel.x * vel.x + vel.z * vel.z) * 13.0);
        long safeDiv = Math.max(1L, rawDiv);
        if (rawDiv < 15L && ((long) returnTimer % safeDiv) == 3L) {
            float pitch = (float) Mth.nextDouble(serverLevel.getRandom(), 0.9, 1.0);
            EntityFixHelper.playSoundAt(serverLevel, x, y + proj.getBbHeight() * 0.5, z, SOUND_SPIN, SoundSource.NEUTRAL, 0.7F, pitch);
        }

        if (hitCooldown > 0) {
            proj.getEntityData().set(VoidOnyxPickaxeProjectileEntity.DATA_HitCooldown, hitCooldown - 1);
        }
    }

    @Unique
    @Nullable
    private static ServerPlayer midnightlurkerbugfix$findOwnerPlayer(ServerLevel level, String ownerName) {
        if (ownerName == null || ownerName.isEmpty()) {
            return null;
        }
        for (ServerPlayer player : level.players()) {
            if (ownerName.equals(player.getDisplayName().getString()) || ownerName.equals(player.getGameProfile().getName())) {
                return player;
            }
        }
        return null;
    }

    @Unique
    private static boolean midnightlurkerbugfix$tryHitEntity(
            ServerLevel level, VoidOnyxPickaxeProjectileEntity proj, String ownerName, double x, double y, double z, boolean triggerReturn
    ) {
        Vec3 center = new Vec3(x, y, z);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(1.0), e -> e != proj && e.isAlive());
        DamageSource ds = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.GENERIC));
        for (LivingEntity target : targets) {
            if (ownerName != null && !ownerName.isEmpty() && ownerName.equals(target.getDisplayName().getString())) {
                continue;
            }
            target.hurt(ds, 7.0F);
            if (triggerReturn && proj.getEntityData().get(VoidOnyxPickaxeProjectileEntity.DATA_ReturnTimer) < 70) {
                proj.getEntityData().set(VoidOnyxPickaxeProjectileEntity.DATA_ReturnTimer, 70);
            }
            EntityFixHelper.playSoundAt(level, x, y + proj.getBbHeight() * 0.5, z, SOUND_HIT, SoundSource.NEUTRAL, 1.0F, 1.0F);
            proj.getEntityData().set(VoidOnyxPickaxeProjectileEntity.DATA_HitCooldown, 10);
            proj.getEntityData().set(
                    VoidOnyxPickaxeProjectileEntity.DATA_EntitiesHit,
                    proj.getEntityData().get(VoidOnyxPickaxeProjectileEntity.DATA_EntitiesHit) + 1
            );
            return true;
        }
        return false;
    }

    @Unique
    private static void midnightlurkerbugfix$returnToOwner(
            ServerLevel level, VoidOnyxPickaxeProjectileEntity proj, ServerPlayer owner, double x, double y, double z
    ) {
        String storedBlockId = proj.getEntityData().get(VoidOnyxPickaxeProjectileEntity.DATA_StoredBlock);
        if (storedBlockId != null && !storedBlockId.isEmpty()) {
            ResourceLocation rl = ResourceLocation.tryParse(storedBlockId.toLowerCase(Locale.ENGLISH));
            Block block = rl != null ? ForgeRegistries.BLOCKS.getValue(rl) : null;
            if (block != null && block != Blocks.AIR) {
                ItemHandlerHelper.giveItemToPlayer(owner, new ItemStack(block, 1));
            }
        }

        owner.getCapability(MidnightlurkerModVariables.PLAYER_VARIABLES).ifPresent(vars -> {
            ItemStack thrown = vars.VoidOnyxPickaxeThrown;
            if (thrown != null && !thrown.isEmpty()) {
                if (EntityFixHelper.isSurvivalOrAdventure(owner)) {
                    int dmg = proj.getEntityData().get(VoidOnyxPickaxeProjectileEntity.DATA_EntitiesHit) * 3
                            + proj.getEntityData().get(VoidOnyxPickaxeProjectileEntity.DATA_BlocksHit) * 4;
                    if (dmg > 0) {
                        thrown.hurtAndBreak(dmg, owner, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
                    }
                }
                if (!thrown.isEmpty()) {
                    ItemStack toGive = thrown.copy();
                    toGive.setCount(1);
                    if (owner.getMainHandItem().isEmpty()) {
                        owner.setItemInHand(InteractionHand.MAIN_HAND, toGive);
                        owner.getInventory().setChanged();
                    } else if (owner.getOffhandItem().isEmpty()) {
                        owner.setItemInHand(InteractionHand.OFF_HAND, toGive);
                        owner.getInventory().setChanged();
                    } else {
                        ItemHandlerHelper.giveItemToPlayer(owner, toGive);
                    }
                }
                vars.VoidOnyxPickaxeThrown = ItemStack.EMPTY;
                vars.markSyncDirty();
            }
        });

        proj.discard();
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, x, y + proj.getBbHeight() * 0.5, z, 20, 0.3, 0.3, 0.3, 0.1);
        EntityFixHelper.playSoundAt(level, x, y + proj.getBbHeight() * 0.5, z, SOUND_DEATH, SoundSource.HOSTILE, 1.0F, 1.0F);
    }
}
