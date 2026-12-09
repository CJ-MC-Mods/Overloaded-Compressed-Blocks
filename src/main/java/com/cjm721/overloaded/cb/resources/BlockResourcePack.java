package com.cjm721.overloaded.cb.resources;

import com.cjm721.overloaded.cb.config.ClientConfig;
import com.google.gson.JsonObject;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.WritableRaster;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static com.cjm721.overloaded.cb.CompressedBlocks.LOGGER;
import static com.cjm721.overloaded.cb.CompressedBlocks.MODID;
import static java.awt.image.BufferedImage.TYPE_INT_RGB;

public class BlockResourcePack {

  public static final BlockResourcePack INSTANCE = new BlockResourcePack();
  private static final ResourceLocation MISSING_TEXTURE = ResourceLocation.fromNamespaceAndPath(MODID, "textures/missing.png");
  private static final Set<String> NAMESPACES = Set.of(MODID);

  private final Map<ResourceLocation, CompressedBlockAssets.CompressedResourceLocation> images = new ConcurrentHashMap<>();
  private final Map<ResourceLocation, BufferedImage> imagesCache = new ConcurrentHashMap<>();
  private final Map<ResourceLocation, String> clientResources = new ConcurrentHashMap<>();
  private final Map<ResourceLocation, String> serverData = new ConcurrentHashMap<>();

  private BlockResourcePack() {
  }

  public void addImage(@Nonnull ResourceLocation res, @Nonnull CompressedBlockAssets.CompressedResourceLocation image) {
    images.put(res, image);
  }

  public void addClientResource(@Nonnull ResourceLocation res, @Nonnull String content) {
    clientResources.put(res, content);
  }

  public void addServerData(@Nonnull ResourceLocation res, @Nonnull String content) {
    serverData.put(res, content);
  }

  public void clearImageCache() {
    imagesCache.clear();
  }

  public void forceGenerateTextures() {
    if (images.isEmpty()) {
      return;
    }
    LOGGER.info("Force Texture Generation Started");
    Instant start = Instant.now();
    images.entrySet().parallelStream()
        .forEach(entry -> getOrGenerateImage(entry.getKey(), entry.getValue()));
    LOGGER.info("Force Texture Generation Ended. Number of Textures: {} Time taken in seconds: {}",
        imagesCache.size(), ChronoUnit.SECONDS.between(start, Instant.now()));
  }

  public PackResources createView(@Nonnull PackLocationInfo locationInfo, @Nonnull PackType packType) {
    return new PackView(locationInfo, packType);
  }

  private BufferedImage getOrGenerateImage(
      @Nonnull ResourceLocation location,
      @Nonnull CompressedBlockAssets.CompressedResourceLocation entry
  ) {
    BufferedImage image = imagesCache.get(location);
    if (image == null) {
      image = generateTexture(entry);
      BufferedImage existing = imagesCache.putIfAbsent(location, image);
      if (existing != null) {
        image = existing;
      }
    }
    return image;
  }

  private InputStream getImageInputStream(@Nonnull ResourceLocation location) throws IOException {
    CompressedBlockAssets.CompressedResourceLocation entry = images.get(location);
    if (entry == null) {
      throw new IOException("No image registered for: " + location);
    }

    BufferedImage image = getOrGenerateImage(location, entry);
    try (ByteArrayOutputStream os = new ByteArrayOutputStream()) {
      ImageIO.write(image, "png", os);
      return new ByteArrayInputStream(os.toByteArray());
    }
  }

  private static ResourceLocation findTexture(@Nonnull CompressedBlockAssets.CompressedResourceLocation locations) {
    ResourceManager manager = Minecraft.getInstance().getResourceManager();
    String fileName = locations.baseBlock.getPath() + ".png";

    if (locations.baseTexture != null) {
      ResourceLocation forceTexture = ResourceLocation.parse(locations.baseTexture);
      if (manager.getResource(forceTexture).isPresent()) {
        return forceTexture;
      } else {
        LOGGER.warn("Unable to find texture from config: {}", locations.baseTexture);
        return MISSING_TEXTURE;
      }
    }

    ResourceLocation vanillaPattern = ResourceLocation.fromNamespaceAndPath(
        locations.baseBlock.getNamespace(), "textures/block/" + fileName);
    if (manager.getResource(vanillaPattern).isPresent()) {
      return vanillaPattern;
    }

    ResourceLocation oldPattern = ResourceLocation.fromNamespaceAndPath(
        locations.baseBlock.getNamespace(), "textures/blocks/" + fileName);
    if (manager.getResource(oldPattern).isPresent()) {
      return oldPattern;
    }

    ResourceLocation baseDirectory = ResourceLocation.fromNamespaceAndPath(
        locations.baseBlock.getNamespace(), "textures/" + fileName);
    if (manager.getResource(baseDirectory).isPresent()) {
      return baseDirectory;
    }

    Map<ResourceLocation, Resource> lastChance = manager.listResources(
        "textures",
        l -> !l.getNamespace().equals(MODID) && l.getPath().endsWith("/" + fileName)
    );

    if (!lastChance.isEmpty()) {
      return lastChance.keySet().iterator().next();
    }

    return MISSING_TEXTURE;
  }

  static BufferedImage generateTexture(@Nonnull CompressedBlockAssets.CompressedResourceLocation locations) {
    LOGGER.debug("Generating Texture for: {}", locations.compressed);

    BufferedImage image;
    ResourceLocation toLoad = findTexture(locations);
    try (InputStream stream = ImageUtil.getTextureInputStream(toLoad)) {
      image = ImageIO.read(stream);
    } catch (IOException e) {
      LOGGER.warn("Unable to load texture: {}", toLoad, e);
      return new BufferedImage(1, 1, TYPE_INT_RGB);
    }

    if (image == null) {
      LOGGER.warn("Decoded null image for texture: {}", toLoad);
      return new BufferedImage(1, 1, TYPE_INT_RGB);
    }

    int scale = locations.compressionAmount + 1;
    int squareSize = Math.min(image.getWidth(), image.getHeight());

    WritableRaster raster = image.getColorModel().createCompatibleWritableRaster(squareSize * scale, squareSize * scale);
    int[] pixels = image.getData().getPixels(0, 0, squareSize, squareSize, (int[]) null);

    for (int x = 0; x < scale; x++) {
      for (int y = 0; y < scale; y++) {
        raster.setPixels(x * squareSize, y * squareSize, squareSize, squareSize, pixels);
      }
    }

    BufferedImage compressedImage = new BufferedImage(image.getColorModel(), raster, image.isAlphaPremultiplied(), null);

    int maxWidth = ClientConfig.INSTANCE != null ? ClientConfig.INSTANCE.maxTextureWidth.get() : 256;
    if (compressedImage.getWidth() > maxWidth) {
      compressedImage = ImageUtil.scaleDownToWidth(compressedImage, maxWidth);
    }
    return compressedImage;
  }

  private class PackView implements PackResources {
    private final PackLocationInfo locationInfo;
    private final PackType packType;

    private PackView(PackLocationInfo locationInfo, PackType packType) {
      this.locationInfo = locationInfo;
      this.packType = packType;
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getRootResource(String... elements) {
      if (elements.length == 1 && "pack.mcmeta".equals(elements[0])) {
        JsonObject root = new JsonObject();
        root.add("pack", createPackMetadataJson());
        byte[] bytes = root.toString().getBytes(StandardCharsets.UTF_8);
        return () -> new ByteArrayInputStream(bytes);
      }
      return null;
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
      if (type != this.packType) {
        return null;
      }

      if (type == PackType.CLIENT_RESOURCES) {
        if (location.getPath().endsWith(".png") && images.containsKey(location)) {
          return () -> getImageInputStream(location);
        }
        String content = clientResources.get(location);
        if (content != null) {
          byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
          return () -> new ByteArrayInputStream(bytes);
        }
      } else if (type == PackType.SERVER_DATA) {
        String content = serverData.get(location);
        if (content != null) {
          byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
          return () -> new ByteArrayInputStream(bytes);
        }
      }
      return null;
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput resourceOutput) {
      if (type != this.packType || !MODID.equals(namespace)) {
        return;
      }

      String prefix = path.isEmpty() ? "" : (path.endsWith("/") ? path : path + "/");

      if (type == PackType.CLIENT_RESOURCES) {
        for (ResourceLocation loc : images.keySet()) {
          if (loc.getNamespace().equals(namespace) && loc.getPath().startsWith(prefix)) {
            resourceOutput.accept(loc, () -> getImageInputStream(loc));
          }
        }
        for (Map.Entry<ResourceLocation, String> entry : clientResources.entrySet()) {
          ResourceLocation loc = entry.getKey();
          if (loc.getNamespace().equals(namespace) && loc.getPath().startsWith(prefix)) {
            byte[] bytes = entry.getValue().getBytes(StandardCharsets.UTF_8);
            resourceOutput.accept(loc, () -> new ByteArrayInputStream(bytes));
          }
        }
      } else if (type == PackType.SERVER_DATA) {
        for (Map.Entry<ResourceLocation, String> entry : serverData.entrySet()) {
          ResourceLocation loc = entry.getKey();
          if (loc.getNamespace().equals(namespace) && loc.getPath().startsWith(prefix)) {
            byte[] bytes = entry.getValue().getBytes(StandardCharsets.UTF_8);
            resourceOutput.accept(loc, () -> new ByteArrayInputStream(bytes));
          }
        }
      }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
      return type == this.packType ? NAMESPACES : Set.of();
    }

    @Nullable
    @Override
    public <T> T getMetadataSection(MetadataSectionSerializer<T> deserializer) {
      if ("pack".equals(deserializer.getMetadataSectionName())) {
        return deserializer.fromJson(createPackMetadataJson());
      }
      return null;
    }

    private JsonObject createPackMetadataJson() {
      JsonObject packData = new JsonObject();
      packData.addProperty("pack_format", SharedConstants.getCurrentVersion().getPackVersion(packType));
      packData.addProperty("description", "Overloaded Compressed Assets");
      return packData;
    }

    @Override
    public PackLocationInfo location() {
      return locationInfo;
    }

    @Override
    public void close() {
    }
  }
}
