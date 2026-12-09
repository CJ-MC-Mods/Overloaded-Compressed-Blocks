package com.cjm721.overloaded.cb.block;

import com.cjm721.overloaded.cb.config.ClientConfig;
import com.cjm721.overloaded.cb.config.CompressedEntry;
import com.cjm721.overloaded.cb.resources.CompressedBlockAssets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nonnull;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.List;

public class BlockCompressed extends Block {

  private static final DecimalFormat NUMBER_FORMAT;

  static {
    NUMBER_FORMAT = new DecimalFormat("#,###");
    NUMBER_FORMAT.setRoundingMode(RoundingMode.HALF_DOWN);
    NUMBER_FORMAT.setMaximumFractionDigits(0);
  }

  private final ResourceLocation registryName;
  private final Block baseBlock;
  private final int compressionLevel;
  private final CompressedEntry entry;

  private BlockCompressed compressed;
  private Block unCompressed;

  BlockCompressed(@Nonnull ResourceLocation registryName, Block baseBlock, CompressedEntry entry, int compressionLevel) {
    super(Properties.ofLegacyCopy(baseBlock)
        .mapColor(baseBlock.defaultMapColor())
        .lightLevel(state -> baseBlock.defaultBlockState().getLightEmission())
        .strength((float) Math.min(baseBlock.defaultDestroyTime() * Math.pow(entry.hardnessMultiplier, compressionLevel), Float.MAX_VALUE)));

    this.registryName = registryName;
    this.baseBlock = baseBlock;
    this.entry = entry;
    this.compressionLevel = compressionLevel;
  }

  @Override
  public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flagIn) {
    if (ClientConfig.INSTANCE != null && ClientConfig.INSTANCE.showHardness.get()) {
      tooltip.add(Component.literal(String.format("Hardness: %s", NUMBER_FORMAT.format(this.defaultDestroyTime()))));
    }

    super.appendHoverText(stack, context, tooltip, flagIn);
  }

  public void registerModel() {
    CompressedBlockAssets.addToClientResourcesQueue(
        new CompressedBlockAssets.CompressedResourceLocation(
            BuiltInRegistries.BLOCK.getKey(this.baseBlock),
            entry.texturePath,
            this.registryName,
            compressionLevel
        ));
  }

  public ResourceLocation getRegistryName() {
    return registryName;
  }

  public Block getBaseBlock() {
    return baseBlock;
  }

  public int getCompressionLevel() {
    return compressionLevel;
  }

  public void setCompressed(BlockCompressed compressed) {
    this.compressed = compressed;
  }

  void setUnCompressed(Block unCompressed) {
    this.unCompressed = unCompressed;
  }
}
