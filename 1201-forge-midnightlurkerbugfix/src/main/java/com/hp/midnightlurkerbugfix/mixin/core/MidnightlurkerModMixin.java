package com.hp.midnightlurkerbugfix.mixin.core;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixConfig;
import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixMod;
import com.hp.midnightlurkerbugfix.helper.CoreFixHelper;
import it.unimi.dsi.fastutil.ints.IntObjectImmutablePair;
import it.unimi.dsi.fastutil.ints.IntObjectPair;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.mcreator.midnightlurker.MidnightlurkerMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.TickTask;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.util.thread.SidedThreadGroups;
import net.minecraftforge.network.NetworkEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MidnightlurkerMod 的核心并发与延迟任务队列缺陷（MCR-01 + MCR-02）：
 * 1. addNetworkMessage 加锁串行化，根治 42 个网络类在并行 FMLCommonSetupEvent 下 messageID++ 竞态；
 * 2. queueServerWork 拦截空回调并将负延迟钳位为 0；
 * 3. tick 单任务执行加异常捕获保护，并在停服时清空静态队列防跨档残留。
 */
@Mixin(MidnightlurkerMod.class)
public abstract class MidnightlurkerModMixin {
    @Shadow(remap = false)
    private static int messageID;

    @Shadow(remap = false)
    @Final
    private static Queue<IntObjectPair<Runnable>> workToBeScheduled;

    @Shadow(remap = false)
    @Final
    private static PriorityQueue<TickTask> workQueue;

    /**
     * 类静态初始化完成后注册停服队列清理钩子。
     */
    @Inject(method = "<clinit>", at = @At("TAIL"), remap = false)
    private static void midnightlurkerbugfix$registerWorkQueueStopHook(CallbackInfo ci) {
        MidnightLurkerBugFixMod.registerServerStopHook(() -> CoreFixHelper.clearServerWorkQueues(workToBeScheduled, workQueue));
    }

    /**
     * 对网络消息注册加锁，确保 messageID 递增与 SimpleChannel 注册原子执行。
     */
    @Inject(method = "addNetworkMessage", at = @At("HEAD"), cancellable = true, remap = false)
    private static <T> void midnightlurkerbugfix$synchronizedAddNetworkMessage(
            Class<T> messageType,
            BiConsumer<T, FriendlyByteBuf> encoder,
            Function<FriendlyByteBuf, T> decoder,
            BiConsumer<T, Supplier<NetworkEvent.Context>> messageConsumer,
            CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)) {
            return;
        }
        synchronized (CoreFixHelper.NETWORK_REGISTER_LOCK) {
            MidnightlurkerMod.PACKET_HANDLER.registerMessage(messageID, messageType, encoder, decoder, messageConsumer);
            messageID++;
        }
        ci.cancel();
    }

    /**
     * 拦截空任务回调，并将负数延迟钳位为 0 后安全入队。
     */
    @Inject(method = "queueServerWork", at = @At("HEAD"), cancellable = true, remap = false)
    private static void midnightlurkerbugfix$safeQueueServerWork(int delay, Runnable action, CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)) {
            return;
        }
        if (action == null) {
            ci.cancel();
            return;
        }
        if (delay < 0) {
            if (Thread.currentThread().getThreadGroup() == SidedThreadGroups.SERVER) {
                workToBeScheduled.add(new IntObjectImmutablePair<>(0, action));
            }
            ci.cancel();
        }
    }

    /**
     * 为服务端延迟队列的每条任务添加异常隔离，避免单任务抛错中断主循环或崩服。
     */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, remap = false)
    private void midnightlurkerbugfix$safeTick(TickEvent.ServerTickEvent event, CallbackInfo ci) {
        if (!MidnightLurkerBugFixConfig.getBool(MidnightLurkerBugFixConfig.FIX_CORE_AND_NETWORK, true)) {
            return;
        }
        if (event.phase == TickEvent.Phase.END) {
            int currentTick = event.getServer().getTickCount();
            synchronized (CoreFixHelper.WORK_QUEUE_LOCK) {
                IntObjectPair<Runnable> work;
                while ((work = workToBeScheduled.poll()) != null) {
                    Runnable runnable = work.right();
                    if (runnable != null) {
                        int safeDelay = Math.max(0, work.leftInt());
                        workQueue.add(new TickTask(currentTick + safeDelay, runnable));
                    }
                }
            }
            while (true) {
                TickTask task;
                synchronized (CoreFixHelper.WORK_QUEUE_LOCK) {
                    if (workQueue.isEmpty() || currentTick < workQueue.peek().getTick()) {
                        break;
                    }
                    task = workQueue.poll();
                }
                if (task != null) {
                    try {
                        task.run();
                    } catch (Throwable t) {
                        CoreFixHelper.logServerWorkError(t);
                    }
                }
            }
        }
        ci.cancel();
    }
}
