package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import java.util.Map;
import net.mcreator.midnightlurker.init.MidnightlurkerModBlocks;
import net.mcreator.midnightlurker.procedures.BeholderOnBlockRightClickedProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 BeholderOnBlockRightClickedProcedure（MCR-31 / MCR-12 / MCR-35）：
 * 1. 进度 xray_vision 授予前判空，防止整合包禁用进度导致 NPE 崩服；
 * 2. 扣物品、改方块、粒子与音效严格限制在服务端执行；
 * 3. 先记录触发手再扣物品，修复只持 1 个回响碎片时无法挥手的顺序问题。
 */
@Mixin(value = BeholderOnBlockRightClickedProcedure.class, remap = false)
public abstract class BeholderOnBlockRightClickedProcedureMixin {
    @Unique
    private static final ResourceLocation MLBF$ADV_XRAY = new ResourceLocation("midnightlurker", "xray_vision");

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mlbf$safeBeholderRightClick(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (entity == null || !(entity instanceof LivingEntity living)) {
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }
        InteractionHand usedHand = null;
        if (living.getMainHandItem().is(Items.ECHO_SHARD)) {
            usedHand = InteractionHand.MAIN_HAND;
        } else if (living.getOffhandItem().is(Items.ECHO_SHARD)) {
            usedHand = InteractionHand.OFF_HAND;
        }
        if (usedHand == null) {
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }

        cir.setReturnValue(InteractionResult.SUCCESS);
        if (world == null || world.isClientSide()) {
            return;
        }

        GameType mode = ProcFixHelper.getEntityGameTypeSafe(entity);
        if (mode != GameType.CREATIVE && mode != GameType.SPECTATOR && entity instanceof Player player) {
            ItemStack held = player.getItemInHand(usedHand);
            if (!held.isEmpty()) {
                held.shrink(1);
                player.getInventory().setChanged();
            }
        }

        if (entity instanceof ServerPlayer serverPlayer) {
            if (!ProcFixHelper.hasAdvancementOrMissing(serverPlayer, MLBF$ADV_XRAY)) {
                ProcFixHelper.grantAdvancementSafe(serverPlayer, MLBF$ADV_XRAY);
            }
        }

        if (world instanceof ServerLevel serverLevel) {
            double cx = Math.floor(x) + 0.5;
            double cy = Math.floor(y) + 0.5;
            double cz = Math.floor(z) + 0.5;
            ProcFixHelper.playSoundSafe(serverLevel, cx, cy, cz, "item.honeycomb.wax_on", SoundSource.BLOCKS, 1.0F, 1.0F);
            serverLevel.sendParticles(ParticleTypes.WAX_ON, cx, cy, cz, 30, 0.3, 0.3, 0.3, 0.1);
            serverLevel.sendParticles(ParticleTypes.SCULK_SOUL, cx, cy, cz, 30, 0.3, 0.3, 0.3, 0.1);
        }

        BlockPos pos = BlockPos.containing(x, y, z);
        BlockState oldState = world.getBlockState(pos);
        BlockState nextState = MidnightlurkerModBlocks.ECHOING_BEHOLDER.get().defaultBlockState();
        for (Map.Entry<Property<?>, Comparable<?>> entry : oldState.getValues().entrySet()) {
            Property targetProp = nextState.getBlock().getStateDefinition().getProperty(entry.getKey().getName());
            if (targetProp != null && nextState.hasProperty(targetProp)) {
                try {
                    nextState = nextState.setValue(targetProp, (Comparable) entry.getValue());
                } catch (Exception ignored) {
                }
            }
        }
        world.setBlock(pos, nextState, 3);
        living.swing(usedHand, true);
    }
}
