package com.cjm721.overloaded.cb.block;

import com.cjm721.overloaded.cb.config.CompressedConfig;
import com.cjm721.overloaded.cb.config.CompressedEntry;
import com.cjm721.overloaded.cb.resources.CompressedBlockAssets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static com.cjm721.overloaded.cb.CompressedBlocks.MODID;

public class CompressedBlockHandler {
  public static List<BlockCompressed> initFromConfig() {
    List<BlockCompressed> compressedBlocks = new LinkedList<>();

    for (CompressedEntry entry : CompressedConfig.getCompressedEntries()) {
      List<Map.Entry<ResourceKey<Block>, Block>> matchedEntries = BuiltInRegistries.BLOCK.entrySet().stream()
          .filter(e -> e.getKey().location().toString().matches(entry.baseRegistryName))
          .toList();

      for (Map.Entry<ResourceKey<Block>, Block> matchedEntry : matchedEntries) {
        Block unCompressed = matchedEntry.getValue();
        ResourceLocation unCompressedKey = matchedEntry.getKey().location();

        for (int i = 0; i < entry.depth; i++) {
          int level = i + 1;
          ResourceLocation compressedKey = ResourceLocation.fromNamespaceAndPath(
              MODID,
              "compressed_" + matchedEntry.getKey().location().getPath() + "_" + level
          );
          BlockCompressed compressedBlock = new BlockCompressed(
              compressedKey,
              matchedEntry.getValue(),
              entry,
              level
          );

          if (entry.recipeEnabled) {
            CompressedBlockAssets.addToRecipes(unCompressedKey, compressedKey);
          }
          CompressedBlockAssets.addToDropLootTable(compressedKey);

          compressedBlock.setUnCompressed(unCompressed);
          if (unCompressed instanceof BlockCompressed prevCompressed) {
            prevCompressed.setCompressed(compressedBlock);
          }
          compressedBlocks.add(compressedBlock);

          unCompressed = compressedBlock;
          unCompressedKey = compressedKey;
        }
      }
    }
    return compressedBlocks;
  }
}
