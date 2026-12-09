package com.cjm721.overloaded.cb.resources;

import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nonnull;

import static com.cjm721.overloaded.cb.CompressedBlocks.MODID;

public class CompressedBlockAssets {

  public static void addToClientResourcesQueue(CompressedResourceLocation location) {
    generateBaseResources(location);
    ResourceLocation rl = getTexturePath(location.compressed);
    BlockResourcePack.INSTANCE.addImage(modifyPath(rl, "textures/", ".png"), location);
  }

  public static void addToRecipes(ResourceLocation unCompressed, ResourceLocation compressed) {
    BlockResourcePack.INSTANCE.addServerData(
        getRecipesPath(unCompressed, "compress"),
        getCompressionRecipe(unCompressed, compressed)
    );
    BlockResourcePack.INSTANCE.addServerData(
        getRecipesPath(compressed, "de_compress"),
        getDeCompressionRecipe(compressed, unCompressed)
    );
  }

  public static void addToDropLootTable(ResourceLocation block) {
    BlockResourcePack.INSTANCE.addServerData(getBlockLootPath(block), getBlockLootDrop(block));
  }

  private static String getBlockState(@Nonnull ResourceLocation location) {
    return String.format("""
        {
          "variants": {
            "": {
              "model": "%s"
            }
          }
        }
        """, getBlockModelPath(location));
  }

  private static String getBlockModel(@Nonnull ResourceLocation location) {
    return String.format("""
        {
          "parent": "minecraft:block/cube_all",
          "textures": {
            "all": "%s"
          }
        }""", getTexturePath(location));
  }

  private static String getItemModel(@Nonnull ResourceLocation location) {
    return String.format("""
        {
          "parent": "%s"
        }""", getBlockModelPath(location));
  }

  private static String getCompressionRecipe(ResourceLocation input, ResourceLocation result) {
    return String.format("""
        {
          "type": "minecraft:crafting_shaped",
          "category": "building",
          "pattern": [
            "NNN",
            "NNN",
            "NNN"
          ],
          "key": {
            "N": {
              "item": "%s"
            }
          },
          "result": {
            "id": "%s",
            "count": 1
          }
        }""", input, result);
  }

  private static String getDeCompressionRecipe(ResourceLocation input, ResourceLocation result) {
    return String.format("""
        {
          "type": "minecraft:crafting_shapeless",
          "category": "building",
          "ingredients": [
            {
              "item": "%s"
            }
          ],
          "result": {
            "id": "%s",
            "count": 9
          }
        }""", input, result);
  }

  private static String getBlockLootDrop(ResourceLocation block) {
    return String.format("""
        {
          "type": "minecraft:block",
          "pools": [
            {
              "name": "%s",
              "rolls": 1.0,
              "bonus_rolls": 0.0,
              "entries": [
                {
                  "type": "minecraft:item",
                  "name": "%s"
                }
              ],
              "conditions": [
                {
                  "condition": "minecraft:survives_explosion"
                }
              ]
            }
          ]
        }""", block.getPath(), block);
  }

  private static ResourceLocation getBlockModelPath(@Nonnull ResourceLocation base) {
    return ResourceLocation.fromNamespaceAndPath(base.getNamespace(), "block/" + base.getPath());
  }

  private static ResourceLocation getItemModelPath(@Nonnull ResourceLocation base) {
    return ResourceLocation.fromNamespaceAndPath(base.getNamespace(), "item/" + base.getPath());
  }

  private static ResourceLocation getTexturePath(@Nonnull ResourceLocation base) {
    return ResourceLocation.fromNamespaceAndPath(base.getNamespace(), "block/" + base.getPath());
  }

  private static ResourceLocation getBlockStatesPath(@Nonnull ResourceLocation base) {
    return ResourceLocation.fromNamespaceAndPath(base.getNamespace(), "blockstates/" + base.getPath() + ".json");
  }

  private static ResourceLocation getRecipesPath(@Nonnull ResourceLocation base, String type) {
    return ResourceLocation.fromNamespaceAndPath(MODID, "recipe/" + type + "_" + base.getNamespace() + "_" + base.getPath() + ".json");
  }

  private static ResourceLocation getBlockLootPath(@Nonnull ResourceLocation block) {
    return ResourceLocation.fromNamespaceAndPath(block.getNamespace(), "loot_table/blocks/" + block.getPath() + ".json");
  }

  private static ResourceLocation modifyPath(ResourceLocation location, String prefix, String suffix) {
    return ResourceLocation.fromNamespaceAndPath(location.getNamespace(), prefix + location.getPath() + suffix);
  }

  private static void generateBaseResources(@Nonnull CompressedResourceLocation locations) {
    BlockResourcePack.INSTANCE.addClientResource(
        getBlockStatesPath(locations.compressed),
        getBlockState(locations.compressed)
    );
    BlockResourcePack.INSTANCE.addClientResource(
        modifyPath(getBlockModelPath(locations.compressed), "models/", ".json"),
        getBlockModel(locations.compressed)
    );
    BlockResourcePack.INSTANCE.addClientResource(
        modifyPath(getItemModelPath(locations.compressed), "models/", ".json"),
        getItemModel(locations.compressed)
    );
  }

  public static class CompressedResourceLocation {
    final ResourceLocation baseBlock;
    final String baseTexture;
    final ResourceLocation compressed;
    final int compressionAmount;

    public CompressedResourceLocation(
        ResourceLocation baseBlock,
        String baseTexture,
        @Nonnull ResourceLocation compressed,
        int compressionAmount
    ) {
      this.baseBlock = baseBlock;
      this.baseTexture = baseTexture;
      this.compressed = compressed;
      this.compressionAmount = compressionAmount;
    }
  }
}
