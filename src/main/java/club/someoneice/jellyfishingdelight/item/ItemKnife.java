package club.someoneice.jellyfishingdelight.item;

import club.someoneice.jellyfishingdelight.core.ModMaterials;
import net.minecraft.world.item.Tier;
import vectorwing.farmersdelight.common.item.KnifeItem;

public final class ItemKnife extends KnifeItem {
  public static final ItemKnife SCRAP_METAL = new ItemKnife(ModMaterials.SCRAP_METAL);
  public static final ItemKnife CHROME_METAL = new ItemKnife(ModMaterials.CHROME_METAL);

  private ItemKnife(final Tier tier) {
    super(tier, 0, 0.0f, new Properties().durability(2000));
  }

  public static ItemKnife getScrapMetal() {
    return SCRAP_METAL;
  }

  public static ItemKnife getChromeMetal() {
    return CHROME_METAL;
  }
}
