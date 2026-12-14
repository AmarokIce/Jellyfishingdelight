package club.someoneice.jellyfishingdelight.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class ItemDeepasta extends Item {
  public ItemDeepasta() {
    super(
        new Properties()
            .food(new FoodProperties.Builder().nutrition(4).saturationMod(0.2f).build()));
  }

  @Override
  public ItemStack finishUsingItem(
      final ItemStack stack, final Level level, final LivingEntity livingEntity) {
    if (level.isClientSide()) {
      return super.finishUsingItem(stack, level, livingEntity);
    }

    if (level.getRandom().nextDouble() < 0.5) {
      livingEntity.addEffect(new MobEffectInstance(MobEffects.HUNGER, 20 * 20));
    }

    return super.finishUsingItem(stack, level, livingEntity);
  }
}
