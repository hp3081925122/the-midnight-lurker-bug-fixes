package com.hp.midnightlurkerbugfix.mixin.procedures;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import javax.annotation.Nullable;
import net.mcreator.midnightlurker.procedures.LurkerconfigoldProcedure;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.loading.FMLPaths;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 LurkerconfigoldProcedure 启动期先打开 FileReader 后判 exists()，
 * 导致每次启动必抛 FileNotFoundException 刷屏以及空文件 NPE、文件句柄未关闭问题。
 */
@Mixin(value = LurkerconfigoldProcedure.class, remap = false)
public abstract class LurkerconfigoldProcedureMixin {
    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void mlbf$safeReadLegacyConfig(@Nullable Event event, CallbackInfo ci) {
        ci.cancel();
        File lurker = FMLPaths.CONFIGDIR.get().resolve("midnightlurkerconfig.json").toFile();
        if (!lurker.exists() || !lurker.isFile()) {
            return;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(lurker), StandardCharsets.UTF_8))) {
            JsonObject json = new Gson().fromJson(reader, JsonObject.class);
            if (json == null) {
                return;
            }
            String deprecatedKey = "this config file is now deprecated. use the new one named \"midnightlurker_config\"";
            if (!json.has(deprecatedKey)) {
                json.addProperty(deprecatedKey, 0);
                Gson pretty = new GsonBuilder().setPrettyPrinting().create();
                try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(lurker), StandardCharsets.UTF_8)) {
                    writer.write(pretty.toJson(json));
                }
            }
        } catch (Exception ignored) {
        }
    }
}
