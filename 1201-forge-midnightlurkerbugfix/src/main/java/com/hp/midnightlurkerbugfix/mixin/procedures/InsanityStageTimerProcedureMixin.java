package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.mcreator.midnightlurker.procedures.InsanityStageTimerProcedure;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 服务端与通用侧治理 InsanityStageTimerProcedure（2932 行核心总控）：
 * 1. 拦截 4 处 /stopsound @a 改为仅向当前玩家发送定向停音包；
 * 2. 拦截 2 处跨维传送错发的 ClientboundGameEventPacket.WIN_GAME 终末之诗坏包；
 * 3. 消除 L1756 对已订阅 PlayerTickEvent 的 EncounterProcProcedure 的重复调用；
 * 4. 节流并限域高频大范围实体扫描，同时消除 InsanityReset 0->1->0 每刻震荡与双标脏。
 * 注：客户端远程玩家隔离与本地图腾动画逻辑位于 mixin/client/InsanityStageTimerClientMixin。
 */
@Mixin(InsanityStageTimerProcedure.class)
public abstract class InsanityStageTimerProcedureMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            remap = false
    )
    private static void mlbf$pushContext(
            @Nullable Event event,
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci
    ) {
        ProcFixHelper.pushInsanityEntity(entity);
    }

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("RETURN"),
            remap = false
    )
    private static void mlbf$clearContext(
            @Nullable Event event,
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci
    ) {
        ProcFixHelper.clearInsanityEntity();
    }

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/commands/Commands;performPrefixedCommand(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;)I"
            )
    )
    private static int mlbf$redirectStopsound(Commands commands, CommandSourceStack source, String command) {
        return ProcFixHelper.interceptStopsoundCommand(source, command, ProcFixHelper.getCurrentInsanityEntity(), 160.0);
    }

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"
            )
    )
    private static void mlbf$dropWinGamePacket(ServerGamePacketListenerImpl connection, Packet<?> packet) {
        // 丢弃 MCR-46 手工伪造的 WIN_GAME 终末之诗事件包，交由原版 ServerPlayer#teleportTo 标准同步跨维状态
        if (ProcFixHelper.isTpsFixEnabled() && packet instanceof ClientboundGameEventPacket) {
            return;
        }
        connection.send(packet);
    }

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/mcreator/midnightlurker/procedures/EncounterProcProcedure;execute(Lnet/minecraft/world/entity/Entity;)V"
            ),
            remap = false
    )
    private static void mlbf$skipDuplicateEncounterProc(Entity entity) {
        // EncounterProcProcedure 自身已通过 @EventBusSubscriber 监听 PlayerTickEvent，禁止此处重复调用
    }

    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
            )
    )
    private static <T extends Entity> List<T> mlbf$filterLargeEntityScans(
            LevelAccessor world,
            Class<T> entityClass,
            AABB area,
            Predicate<? super T> predicate
    ) {
        return ProcFixHelper.filterInsanityEntityScan(world, entityClass, area, predicate);
    }
}
