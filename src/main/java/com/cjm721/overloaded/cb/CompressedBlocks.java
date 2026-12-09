package com.cjm721.overloaded.cb;

import com.cjm721.overloaded.cb.block.BlockCompressed;
import com.cjm721.overloaded.cb.block.CompressedBlockHandler;
import com.cjm721.overloaded.cb.block.CompressedBlockItem;
import com.cjm721.overloaded.cb.config.ClientConfig;
import com.cjm721.overloaded.cb.resources.BlockResourcePack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import static com.cjm721.overloaded.cb.CompressedBlocks.MODID;

@Mod(MODID)
public class CompressedBlocks {

  public static final Logger LOGGER = LogManager.getLogger();
  public static final String MODID = "overloaded_cb";

  public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
      DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

  public static List<BlockCompressed> blocks = List.of();

  public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ITEM_GROUP =
      CREATIVE_MODE_TABS.register("overloaded_compressed_blocks", () -> CreativeModeTab.builder()
          .title(Component.translatable("itemGroup.Overloaded_Compressed_Blocks"))
          .icon(() -> new ItemStack(Items.COBBLESTONE))
          .displayItems((parameters, output) -> {
            List<BlockCompressed> sorted = new ArrayList<>(blocks);
            sorted.sort(Comparator.<BlockCompressed, String>comparing(
                    b -> BuiltInRegistries.BLOCK.getKey(b.getBaseBlock()).toString())
                .thenComparingInt(BlockCompressed::getCompressionLevel));
            for (BlockCompressed block : sorted) {
              output.accept(block);
            }
          })
          .build());

  public CompressedBlocks(IEventBus modEventBus, ModContainer modContainer) {
    ClientConfig.init(modContainer);
    CREATIVE_MODE_TABS.register(modEventBus);

    modEventBus.addListener(EventPriority.LOWEST, this::onRegister);
    modEventBus.addListener(this::onAddPackFinders);
    if (FMLEnvironment.dist == Dist.CLIENT) {
      modEventBus.addListener(this::onRegisterClientReloadListeners);
    }

    NeoForge.EVENT_BUS.addListener(this::onBreakSpeed);
    NeoForge.EVENT_BUS.addListener(this::onHarvestCheck);
  }

  private void onRegisterClientReloadListeners(RegisterClientReloadListenersEvent event) {
    event.registerReloadListener((PreparableReloadListener.PreparationBarrier barrier, ResourceManager resourceManager,
        ProfilerFiller preparationsProfiler, ProfilerFiller reloadProfiler,
        Executor backgroundExecutor, Executor gameExecutor) ->
        CompletableFuture.runAsync(() -> {
          if (ClientConfig.INSTANCE != null && !ClientConfig.INSTANCE.generateTexturesLazy.get()) {
            BlockResourcePack.INSTANCE.forceGenerateTextures();
          }
        }, backgroundExecutor).thenCompose(barrier::wait)
    );
  }

  private void onRegister(RegisterEvent event) {
    if (event.getRegistryKey().equals(Registries.BLOCK)) {
      blocks = CompressedBlockHandler.initFromConfig();
      LOGGER.info("Registering {} compressed blocks", blocks.size());

      boolean isClient = FMLEnvironment.dist == Dist.CLIENT;
      event.register(Registries.BLOCK, helper -> {
        for (BlockCompressed block : blocks) {
          helper.register(block.getRegistryName(), block);
          if (isClient) {
            block.registerModel();
          }
        }
      });
    } else if (event.getRegistryKey().equals(Registries.ITEM)) {
      event.register(Registries.ITEM, helper -> {
        for (BlockCompressed block : blocks) {
          helper.register(block.getRegistryName(), new CompressedBlockItem(block));
        }
      });
    }
  }

  private void onAddPackFinders(AddPackFindersEvent event) {
    PackType packType = event.getPackType();
    String id = packType == PackType.CLIENT_RESOURCES ? "overloaded_cb_assets" : "overloaded_cb_data";
    String title = packType == PackType.CLIENT_RESOURCES
        ? "Overloaded Compressed Assets"
        : "Overloaded Compressed Data";

    event.addRepositorySource(consumer -> {
      PackLocationInfo locationInfo = new PackLocationInfo(
          id,
          Component.literal(title),
          PackSource.BUILT_IN,
          Optional.empty()
      );
      Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
        @Override
        public PackResources openPrimary(PackLocationInfo info) {
          if (packType == PackType.CLIENT_RESOURCES) {
            BlockResourcePack.INSTANCE.reloadImageCache();
          }
          return BlockResourcePack.INSTANCE.createView(info, packType);
        }

        @Override
        public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) {
          return openPrimary(info);
        }
      };
      Pack pack = Pack.readMetaAndCreate(
          locationInfo,
          supplier,
          packType,
          new PackSelectionConfig(true, Pack.Position.BOTTOM, false)
      );
      if (pack != null) {
        consumer.accept(pack);
      }
    });
  }

  private void onBreakSpeed(PlayerEvent.BreakSpeed event) {
    if (event.getState().getBlock() instanceof BlockCompressed compressed
        && !(compressed.getBaseBlock() instanceof BlockCompressed)) {
      BlockState baseState = compressed.getBaseBlock().defaultBlockState();
      float baseSpeed = event.getEntity().getDigSpeed(baseState, event.getPosition().orElse(BlockPos.ZERO));
      event.setNewSpeed(baseSpeed);
    }
  }

  private void onHarvestCheck(PlayerEvent.HarvestCheck event) {
    if (event.getTargetBlock().getBlock() instanceof BlockCompressed compressed
        && !(compressed.getBaseBlock() instanceof BlockCompressed)) {
      BlockState baseState = compressed.getBaseBlock().defaultBlockState();
      event.setCanHarvest(event.getEntity().hasCorrectToolForDrops(
          baseState,
          event.getEntity().level(),
          event.getEntity().blockPosition()
      ));
    }
  }
}
