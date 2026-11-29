package com.hp.midnightlurkerbugfix.mixin.entities;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.helper.EntityFixHelper;
import net.mcreator.midnightlurker.entity.DiscipleEntity;
import net.mcreator.midnightlurker.entity.VillagerOutcastEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * 修复 DiscipleEntity 匿名冲锋 Goal 缺失目标判空导致的 NPE 崩服，
 * 以及飞行随机漫步盲选地下实心岩层触发三维 A* 卡顿的问题。
 */
@Mixin(DiscipleEntity.class)
public abstract class DiscipleEntityMixin {
    @Inject(method = "registerGoals", at = @At("HEAD"), cancellable = true)
    private void midnightlurkerbugfix$registerSafeGoals(CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_ENTITIES_AI_AND_PROJECTILES, true)) {
            return;
        }
        ci.cancel();
        DiscipleEntity self = (DiscipleEntity) (Object) this;
        self.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(self, Player.class, true, true));
        self.goalSelector.addGoal(2, new MeleeAttackGoal(self, 1.0, true) {
            @Override
            protected double getAttackReachSqr(LivingEntity entity) {
                return 4.41;
            }
        });
        self.goalSelector.addGoal(3, new Goal() {
            {
                this.setFlags(EnumSet.of(Flag.MOVE));
            }

            @Override
            public boolean canUse() {
                return EntityFixHelper.hasAliveTarget(self) && !self.getMoveControl().hasWanted();
            }

            @Override
            public boolean canContinueToUse() {
                return self.getMoveControl().hasWanted() && EntityFixHelper.hasAliveTarget(self);
            }

            @Override
            public void start() {
                LivingEntity target = self.getTarget();
                if (target == null || !target.isAlive()) {
                    return;
                }
                Vec3 pos = target.getEyePosition(1.0F);
                self.getMoveControl().setWantedPosition(pos.x, pos.y, pos.z, 1.2);
            }

            @Override
            public void tick() {
                LivingEntity target = self.getTarget();
                if (target == null || !target.isAlive()) {
                    return;
                }
                if (self.getBoundingBox().intersects(target.getBoundingBox())) {
                    self.doHurtTarget(target);
                } else if (self.distanceToSqr(target) < 16.0) {
                    Vec3 pos = target.getEyePosition(1.0F);
                    self.getMoveControl().setWantedPosition(pos.x, pos.y, pos.z, 1.2);
                }
            }
        });
        self.goalSelector.addGoal(4, new RandomStrollGoal(self, 1.0, 20) {
            @Nullable
            @Override
            protected Vec3 getPosition() {
                RandomSource random = self.getRandom();
                for (int attempt = 0; attempt < 6; attempt++) {
                    double dirX = self.getX() + (random.nextFloat() * 2.0F - 1.0F) * 16.0F;
                    double dirY = self.getY() + (random.nextFloat() * 2.0F - 1.0F) * 10.0F;
                    double dirZ = self.getZ() + (random.nextFloat() * 2.0F - 1.0F) * 16.0F;
                    BlockPos pos = BlockPos.containing(dirX, dirY, dirZ);
                    if (self.level().hasChunkAt(pos) && self.level().isEmptyBlock(pos)) {
                        return new Vec3(dirX, dirY, dirZ);
                    }
                }
                return null;
            }
        });
        self.targetSelector.addGoal(5, new HurtByTargetGoal(self).setAlertOthers());
        self.goalSelector.addGoal(6, new RandomLookAroundGoal(self));
        self.goalSelector.addGoal(7, new FloatGoal(self));
        self.targetSelector.addGoal(8, new NearestAttackableTargetGoal<>(self, VillagerOutcastEntity.class, true, true));
    }
}
