package com.hp.midnightlurkerbugfix;

import java.nio.file.Path;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The Midnight Lurker Bug Fixes 主入口。
 * 负责注册配置、顶部内置客户端覆盖资源包（流式音频/动画帧/汉化键）及停服队列清理。
 */
@Mod(MidnightLurkerBugFixMod.MOD_ID)
public final class MidnightLurkerBugFixMod {
    public static final String MOD_ID = "midnightlurkerbugfix";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    private static final java.util.List<Runnable> SERVER_STOP_HOOKS = new java.util.concurrent.CopyOnWriteArrayList<>();

    public MidnightLurkerBugFixMod() {
        ModLoadingContext.get().registerConfig(
                ModConfig.Type.COMMON,
                MidnightLurkerBugFixConfig.SPEC,
                MOD_ID + "-common.toml"
        );
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::onAddPackFinders);

        MinecraftForge.EVENT_BUS.addListener(com.hp.midnightlurkerbugfix.helper.ProcFixHelper::onPlayerChangedDimension);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopping);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);
    }

    public static void registerServerStopHook(Runnable hook) {
        if (hook != null) {
            SERVER_STOP_HOOKS.add(hook);
        }
    }

    private void onServerStopping(ServerStoppingEvent event) {
        runStopHooks();
    }

    private void onServerStopped(ServerStoppedEvent event) {
        runStopHooks();
    }

    private static void runStopHooks() {
        for (Runnable hook : SERVER_STOP_HOOKS) {
            try {
                hook.run();
            } catch (Throwable t) {
                LOGGER.error("Error running server stop cleanup hook", t);
            }
        }
    }

    private void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        try {
            var modFileInfo = ModList.get().getModFileById(MOD_ID);
            if (modFileInfo == null) {
                return;
            }
            Path packPath = modFileInfo.getFile().findResource("resourcepacks/midnightlurkerbugfix_overrides");
            Pack pack = Pack.readMetaAndCreate(
                    MOD_ID + ":overrides",
                    Component.literal("The Midnight Lurker Bug Fixes Overrides"),
                    true,
                    id -> new PathPackResources(id, packPath, true),
                    PackType.CLIENT_RESOURCES,
                    Pack.Position.TOP,
                    PackSource.BUILT_IN
            );
            if (pack != null) {
                event.addRepositorySource(consumer -> consumer.accept(pack));
            }
        } catch (Throwable t) {
            LOGGER.error("Failed to register TOP override resource pack", t);
        }
    }
}
