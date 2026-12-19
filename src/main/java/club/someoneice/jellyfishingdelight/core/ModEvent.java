package club.someoneice.jellyfishingdelight.core;

import blueduck.jellyfishing.registry.ModBlocks;
import blueduck.jellyfishing.registry.ModItems;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import javax.annotation.CheckForNull;
import javax.annotation.Nonnull;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

@Mod.EventBusSubscriber
public final class ModEvent {
  private static final ImmutableList<Direction> ROUND =
      ImmutableList.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST);
  private static final ImmutableList<Supplier<Block>> CORAL_PLANTS =
      ImmutableList.of(ModBlocks.CORAL_PLANT, ModBlocks.TUBE_PLANT, ModBlocks.LANTERN_PLANT, ModBlocks.DEEP_SPROUT);
  private static final ImmutableMap<Supplier<Item>, Supplier<Block>> krabbyPattyItems =
      ImmutableMap.of(
          ModItems.KRABBY_PATTY, BlockList.KRABBY_PATTY,
          ItemList.JELLY_KRABBY_PATTY, BlockList.JELLY_KRABBY_PATTY,
          ItemList.BLUE_JELLY_KRABBY_PATTY, BlockList.BLUE_JELLY_KRABBY_PATTY,
          ItemList.CHILDREN_KRABBY_PATTY, BlockList.CHILDREN_KRABBY_PATTY);

  @SuppressWarnings("deprecation")
  private static boolean setPlant(
      final Level world, final BlockPos pos, final Block block, final ItemStack item, final boolean isCreative) {
    if (!world.getBlockState(pos).getValue(BlockStateProperties.WATERLOGGED)) {
      return false;
    }

    if (!isCreative) {
      item.shrink(1);
    }

    BoneMealItem.addGrowthParticles(world, pos, 15);
    ROUND.forEach(it -> {
      final var nPos = pos.relative(it);

      final boolean flagInWater = world.getFluidState(nPos).is(FluidTags.WATER);
      final boolean flagCanSurvive = block.canSurvive(world.getBlockState(nPos), world, nPos);
      final boolean flagRandom = world.getRandom().nextDouble() > 0.3;

      if (!flagInWater || !flagCanSurvive || !flagRandom) {
        return;
      }

      world.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, nPos, 0);
      final var state = block.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true);
      world.setBlockAndUpdate(nPos, state);
    });

    return true;
  }

  private static boolean putKrabbyPatty(
      final Level world,
      final BlockPos pos,
      final Player player,
      final ItemStack item,
      @Nullable final Direction face,
      final InteractionHand hand,
      final BlockHitResult hit) {
    if (world.isClientSide()) {
      return true;
    }

    final boolean flagIsShiftDown = player.isShiftKeyDown();
    final boolean flagFaceNonnull = Objects.nonNull(face);
    final boolean flagItemIsNotEmpty = !item.isEmpty();

    if (!flagIsShiftDown || !flagFaceNonnull || !flagItemIsNotEmpty) {
      return false;
    }

    @CheckForNull
    final Map.Entry<Supplier<Item>, Supplier<Block>> krabbyPattyBlock =
        krabbyPattyItems.entrySet().stream().filter(it -> item.is(it.getKey().get())).findFirst().orElse(null);

    if (Objects.isNull(krabbyPattyBlock)) {
      return false;
    }

    @Nonnull final Block block = krabbyPattyBlock.getValue().get();
    if (!block.isEnabled(world.enabledFeatures())) {
      return false;
    }

    final BlockState state = block.getStateForPlacement(new BlockPlaceContext(player, hand, item, hit));
    final BlockPos posIn = !world.getBlockState(pos).canBeReplaced() ? pos.relative(face) : pos;

    final boolean flagNonNull = Objects.nonNull(state);
    final boolean flagCanBeReplace = world.getBlockState(posIn).canBeReplaced();
    final boolean flagCanSetBlock = world.setBlock(posIn, state, 11);

    if (!flagNonNull || !flagCanBeReplace || !flagCanSetBlock) {
      return false;
    }

    final SoundType soundtype = state.getSoundType(world, posIn, player);
    world.playSound(
        player,
        posIn,
        state.getSoundType(world, posIn, player).getPlaceSound(),
        SoundSource.BLOCKS,
        (soundtype.getVolume() + 1.0F) / 2.0F,
        soundtype.getPitch() * 0.8F);
    world.gameEvent(GameEvent.BLOCK_PLACE, posIn, GameEvent.Context.of(player, state));

    if (!player.getAbilities().instabuild) {
      item.shrink(1);
    }

    return true;
  }

  private static boolean useBoneMeal(final Level world, final BlockPos pos, final ItemStack item, final Player player) {

    final BlockState state = world.getBlockState(pos);
    if (!state.is(ModBlocks.TALL_LANTERN_PLANT.get())) {
      BoneMealItem.addGrowthParticles(world, pos, 15);
      world.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 0);
      world.addFreshEntity(
          new ItemEntity(
              world,
              pos.getX(),
              pos.getY(),
              pos.getZ(),
              ModBlocks.TALL_LANTERN_PLANT.get().asItem().getDefaultInstance()));
      return true;
    }

    final Optional<Block> opt = CORAL_PLANTS.stream().map(Supplier::get).filter(state::is).findFirst();

    if (opt.isEmpty()) {
      return false;
    }

    final Block block = opt.get();
    return setPlant(world, pos, block, item, player.isCreative());
  }

  @SubscribeEvent
  public static void onUsingItem(final PlayerInteractEvent.RightClickBlock event) {
    final Player player = event.getEntity();
    final Level world = event.getLevel();
    final ItemStack item = event.getItemStack();
    final BlockPos pos = event.getPos();

    if (item.is(Items.BONE_MEAL)) {
      final boolean flag = ModEvent.useBoneMeal(world, pos, item, player);
      final InteractionResult result = flag ? InteractionResult.SUCCESS : InteractionResult.PASS;
      event.setCancellationResult(result);
      return;
    }

    final boolean flag =
        ModEvent.putKrabbyPatty(world, pos, player, item, event.getFace(), event.getHand(), event.getHitVec());
    final InteractionResult result = flag ? InteractionResult.SUCCESS : InteractionResult.PASS;
    event.setCancellationResult(result);
  }
}
