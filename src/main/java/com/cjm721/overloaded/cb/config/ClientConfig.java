package com.cjm721.overloaded.cb.config;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class ClientConfig {

  public static ClientConfig INSTANCE;
  public static ModConfigSpec SPEC;

  public static void init(ModContainer modContainer) {
    Pair<ClientConfig, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(ClientConfig::new);
    INSTANCE = pair.getLeft();
    SPEC = pair.getRight();

    modContainer.registerConfig(ModConfig.Type.CLIENT, SPEC);
  }

  public final ModConfigSpec.BooleanValue showHardness;
  public final ModConfigSpec.IntValue maxTextureWidth;
  public final ModConfigSpec.BooleanValue generateTexturesLazy;
  public final ModConfigSpec.IntValue threadsToKeepFree;

  ClientConfig(ModConfigSpec.Builder builder) {
    maxTextureWidth = builder.comment("The max width of a single tiled texture.")
        .defineInRange("maxTextureWidth", 256, 1, Integer.MAX_VALUE);

    generateTexturesLazy = builder.comment("Build textures only when the texture is requested. This disables multithreaded generation.")
        .define("generateTexturesLazy", false);

    showHardness = builder.comment("Should hardness be shown on the tooltip")
        .define("showHardness", true);

    threadsToKeepFree = builder.comment("How many system threads to keep free when generating textures. Smaller values mean faster generation but can cause 100% CPU utilization. Will always use at least 1 thread")
        .defineInRange("threadsToKeepFree", 2, 0, Integer.MAX_VALUE);
  }
}
