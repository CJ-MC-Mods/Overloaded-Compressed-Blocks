package com.cjm721.overloaded.cb.resources;

import net.minecraft.resources.ResourceLocation;

import java.awt.image.BufferedImage;

class TextureEntry {

  final BufferedImage baseImage;
  final BufferedImage image;
  final ResourceLocation location;
  final int maxTextureWidth;

  TextureEntry(BufferedImage baseImage, ResourceLocation location, BufferedImage image, int maxTextureWidth) {
    this.baseImage = baseImage;
    this.location = location;
    this.image = image;
    this.maxTextureWidth = maxTextureWidth;
  }
}
