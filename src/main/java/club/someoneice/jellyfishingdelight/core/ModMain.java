package club.someoneice.jellyfishingdelight.core;

import club.someoneice.jellyfishingdelight.block.TileGrill;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ModMain.MODID)
public final class ModMain {
  public static final String MODID = "jellyfishingdelight";

  public ModMain(final FMLJavaModLoadingContext context) {
    final IEventBus modEventBus = context.getModEventBus();

    TileList.TILES.register(modEventBus);
    BlockList.BLOCKS.register(modEventBus);
    ItemList.ITEMS.register(modEventBus);
    ModTab.TABS.register(modEventBus);

    modEventBus.register(this);

    MinecraftForge.EVENT_BUS.addListener(TileGrill::onRenderTick);
  }

  @SubscribeEvent
  public void clientEvent(final FMLClientSetupEvent event) {
    event.enqueueWork(() -> {
      ItemBlockRenderTypes.setRenderLayer(BlockList.FISH_TANK.get(), RenderType.cutout());
      ItemBlockRenderTypes.setRenderLayer(BlockList.CHILDREN_KRABBY_PATTY.get(), RenderType.cutout());
      ItemBlockRenderTypes.setRenderLayer(BlockList.KRABBY_PATTY.get(), RenderType.cutout());
      ItemBlockRenderTypes.setRenderLayer(BlockList.JELLY_KRABBY_PATTY.get(), RenderType.cutout());
      ItemBlockRenderTypes.setRenderLayer(BlockList.BLUE_JELLY_KRABBY_PATTY.get(), RenderType.cutout());
    });
  }

  @SubscribeEvent
  public void clientRender(final EntityRenderersEvent.RegisterRenderers event) {
    event.registerBlockEntityRenderer(TileList.GRILL.get(), RendererGrill::new);
  }
}
