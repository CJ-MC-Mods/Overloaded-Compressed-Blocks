package com.cjm721.overloaded.cb.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.neoforged.fml.loading.FMLPaths;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class CompressedConfig {
  private static final CompressedEntry[] defaults = new CompressedEntry[]{
      new CompressedEntry("minecraft:cobblestone", null, 16, 9.0f, true),
      new CompressedEntry("minecraft:sand", null, 16, 9.0f, true),
      new CompressedEntry("minecraft:stone", null, 16, 9.0f, true),
      new CompressedEntry("minecraft:obsidian", null, 16, 9.0f, true),
      new CompressedEntry("minecraft:netherrack", null, 16, 9.0f, true),
      new CompressedEntry("minecraft:dirt", null, 16, 9.0f, true),
      new CompressedEntry("minecraft:gravel", null, 16, 9.0f, true),
      new CompressedEntry("minecraft:.*_log", null, 16, 9.0f, true),
      new CompressedEntry("minecraft:.*_wool", null, 16, 9.0f, true),
      new CompressedEntry("minecraft:.*_concrete$", null, 16, 9.0f, true),
  };

  private static CompressedEntry[] entries;

  public static CompressedEntry[] getCompressedEntries() {
    if (entries != null) {
      return entries;
    }

    try {
      File dir = FMLPaths.CONFIGDIR.get().resolve("overloaded_compressed_blocks").toFile();
      dir.mkdirs();

      File file = dir.toPath().resolve("compressed.json").toFile();

      Gson gson = new GsonBuilder().setPrettyPrinting().create();
      if (!file.exists()) {
        String json = gson.toJson(defaults, defaults.getClass());
        try (FileWriter writer = new FileWriter(file)) {
          writer.write(json);
        }
        return entries = defaults;
      }

      try (FileReader reader = new FileReader(file)) {
        return entries = gson.fromJson(reader, CompressedEntry[].class);
      }
    } catch (IOException e) {
      throw new RuntimeException("Failed to load compressed blocks config", e);
    }
  }
}
