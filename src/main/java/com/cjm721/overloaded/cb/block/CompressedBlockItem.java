package com.cjm721.overloaded.cb.block;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import static com.cjm721.overloaded.cb.CompressedBlocks.MODID;

public class CompressedBlockItem extends BlockItem {

  private final BlockCompressed compressedBlock;

  public CompressedBlockItem(BlockCompressed blockIn) {
    super(blockIn, new Item.Properties());
    this.compressedBlock = blockIn;
  }

  @Override
  public Component getName(ItemStack stack) {
    return Component.literal(compressedBlock.getCompressionLevel() + "x ")
        .append(Component.translatable(MODID + ".text.compressed"))
        .append(" ")
        .append(compressedBlock.getBaseBlock().getName());
  }

  public BlockCompressed getCompressedBlock() {
    return compressedBlock;
  }
}
