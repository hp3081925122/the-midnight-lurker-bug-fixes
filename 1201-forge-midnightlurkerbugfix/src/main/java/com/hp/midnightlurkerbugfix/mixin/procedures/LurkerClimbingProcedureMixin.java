package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.procedures.LurkerClimbingProcedure;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 LurkerClimbingProcedure 每刻双端执行 3 次 100^3 Entity.class 全实体排序扫描的热点，
 * 直接 O(1) 使用 mob.getTarget() 完成爬墙判定与转向。
 */
@Mixin(value = LurkerClimbingProcedure.class, remap = false)
public abstract class LurkerClimbingProcedureMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$optimizedClimbing(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!ProcFixHelper.isTpsFixEnabled()) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide() || !(entity instanceof MidnightLurkerEntity lurker)) {
            return;
        }

        LivingEntity target = ((Mob) lurker).getTarget();
        boolean hasValidTarget = target != null && target.isAlive() && target.distanceToSqr(x, y, z) <= 2500.0;

        boolean wallEast = mlbf$isThreeHighWall(world, x + 1.0, y, z);
        boolean wallWest = mlbf$isThreeHighWall(world, x - 1.0, y, z);
        boolean wallSouth = mlbf$isThreeHighWall(world, x, y, z + 1.0);
        boolean wallNorth = mlbf$isThreeHighWall(world, x, y, z - 1.0);
        Direction facing = lurker.getDirection();

        if (wallEast || wallWest || wallSouth || wallNorth) {
            if (hasValidTarget && target.getY() > lurker.getY()) {
                lurker.getEntityData().set(MidnightLurkerEntity.DATA_Climbing, true);
            }
        } else {
            boolean frontBlocked = switch (facing) {
                case EAST -> world.getBlockState(BlockPos.containing(x + 1.0, y, z)).canOcclude();
                case WEST -> world.getBlockState(BlockPos.containing(x - 1.0, y, z)).canOcclude();
                case SOUTH -> world.getBlockState(BlockPos.containing(x, y, z + 1.0)).canOcclude();
                case NORTH -> world.getBlockState(BlockPos.containing(x, y, z - 1.0)).canOcclude();
                default -> true;
            };
            if (!frontBlocked) {
                lurker.getEntityData().set(MidnightLurkerEntity.DATA_Climbing, false);
            }
        }

        if (hasValidTarget && target.getY() < lurker.getY()) {
            lurker.getEntityData().set(MidnightLurkerEntity.DATA_Climbing, false);
        }

        if (!Boolean.TRUE.equals(lurker.getEntityData().get(MidnightLurkerEntity.DATA_Climbing))) {
            return;
        }

        if (hasValidTarget && lurker.getDeltaMovement().y < 0.1) {
            lurker.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(target.getX(), target.getY() + 1.7, target.getZ()));
        }

        boolean headroomFree = !world.getBlockState(BlockPos.containing(x, y + 2.0, z)).canOcclude()
                || !world.getBlockState(BlockPos.containing(x, y + 3.0, z)).canOcclude();
        if (headroomFree) {
            Vec3 motion = lurker.getDeltaMovement();
            if (facing == Direction.EAST && world.getBlockState(BlockPos.containing(x + 1.0, y, z)).canOcclude()) {
                lurker.setDeltaMovement(0.2, 0.2, motion.z * 0.25);
                lurker.fallDistance = 0.0F;
            } else if (facing == Direction.WEST && world.getBlockState(BlockPos.containing(x - 1.0, y, z)).canOcclude()) {
                lurker.setDeltaMovement(-0.2, 0.2, motion.z * 0.25);
                lurker.fallDistance = 0.0F;
            } else if (facing == Direction.SOUTH && world.getBlockState(BlockPos.containing(x, y, z + 1.0)).canOcclude()) {
                lurker.setDeltaMovement(motion.x * 0.25, 0.2, 0.2);
                lurker.fallDistance = 0.0F;
            } else if (facing == Direction.NORTH && world.getBlockState(BlockPos.containing(x, y, z - 1.0)).canOcclude()) {
                lurker.setDeltaMovement(motion.x * 0.25, 0.2, -0.2);
                lurker.fallDistance = 0.0F;
            }
        }

        if (lurker.getDeltaMovement().y == 0.2) {
            boolean noVeryClosePlayer = world.getEntitiesOfClass(Player.class, new AABB(x, y, z, x, y, z).inflate(2.5), e -> true).isEmpty();
            if (noVeryClosePlayer) {
                Float snapYaw = null;
                if (facing == Direction.EAST && wallEast) {
                    snapYaw = -90.0F;
                } else if (facing == Direction.WEST && wallWest) {
                    snapYaw = 90.0F;
                } else if (facing == Direction.SOUTH && wallSouth) {
                    snapYaw = 0.0F;
                } else if (facing == Direction.NORTH && wallNorth) {
                    snapYaw = 180.0F;
                }
                if (snapYaw != null) {
                    lurker.setYRot(snapYaw);
                    lurker.setYBodyRot(snapYaw);
                    lurker.setYHeadRot(snapYaw);
                    lurker.yRotO = snapYaw;
                    lurker.yBodyRotO = snapYaw;
                    lurker.yHeadRotO = snapYaw;
                }
            }
        }
    }

    @Unique
    private static boolean mlbf$isThreeHighWall(LevelAccessor world, double bx, double by, double bz) {
        return world.getBlockState(BlockPos.containing(bx, by, bz)).canOcclude()
                && world.getBlockState(BlockPos.containing(bx, by + 1.0, bz)).canOcclude()
                && world.getBlockState(BlockPos.containing(bx, by + 2.0, bz)).canOcclude();
    }
}
