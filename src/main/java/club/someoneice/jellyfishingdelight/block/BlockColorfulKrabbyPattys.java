package club.someoneice.jellyfishingdelight.block;

import club.someoneice.jellyfishingdelight.core.ItemList;
import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BlockColorfulKrabbyPattys extends Block implements SimpleWaterloggedBlock {
  public static final IntegerProperty COLOR = IntegerProperty.create("color", 0, 6);
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

  public static final ImmutableList<Supplier<Item>> KRABBY_PATTIES =
      ImmutableList.of(
          ItemList.PURPLE_KRABBY_PATTY,
          ItemList.BLUE_KRABBY_PATTY,
          ItemList.GREEN_KRABBY_PATTY,
          ItemList.YELLOW_KRABBY_PATTY,
          ItemList.ORANGE_KRABBY_PATTY,
          ItemList.RED_KRABBY_PATTY);

  private static final VoxelShape BOX = box(1f, 0.0f, 1f, 15f, 6, 15f);

  public BlockColorfulKrabbyPattys() {
    super(Properties.copy(Blocks.CAKE).noOcclusion());
    this.registerDefaultState(
        this.defaultBlockState().setValue(COLOR, 6).setValue(WATERLOGGED, false));
  }

  @Override
  public BlockState getStateForPlacement(final BlockPlaceContext pContext) {
    final Level world = pContext.getLevel();
    final FluidState fluidState = world.getFluidState(pContext.getClickedPos());
    final Fluid fluid = fluidState.getType();
    final BlockState state = Objects.requireNonNull(super.getStateForPlacement(pContext));
    return state.setValue(WATERLOGGED, Fluids.WATER.isSame(fluid));
  }

  @Override
  protected void createBlockStateDefinition(
      final StateDefinition.Builder<Block, BlockState> pBuilder) {
    pBuilder.add(COLOR, WATERLOGGED);
  }

  @Override
  public InteractionResult use(
      final BlockState pState,
      final Level pLevel,
      final BlockPos pPos,
      final Player pPlayer,
      final InteractionHand pHand,
      final BlockHitResult pHit) {
    if (pLevel.isClientSide()) {
      return InteractionResult.sidedSuccess(true);
    }

    int color = pState.getValue(COLOR);
    if (color == 0) {
      final ItemStack bowl = new ItemStack(Items.BOWL);
      final ItemEntity entityBowl =
          new ItemEntity(pLevel, pPos.getX(), pPos.getY() + 0.5, pPos.getZ(), bowl);
      pLevel.destroyBlock(pPos, false);
      pLevel.addFreshEntity(entityBowl);
      return InteractionResult.SUCCESS;
    }

    pPlayer.addItem(KRABBY_PATTIES.get(--color).get().getDefaultInstance());
    pLevel.setBlock(pPos, pState.setValue(COLOR, color), Block.UPDATE_CLIENTS);

    return InteractionResult.SUCCESS;
  }

  @Override
  public List<ItemStack> getDrops(final BlockState pState, final LootParams.Builder pParams) {
    final List<ItemStack> drops = super.getDrops(pState, pParams);
    final int color = pState.getValue(COLOR);
    for (int i = 0; i <= color; i++) {
      drops.add(KRABBY_PATTIES.get(i).get().getDefaultInstance());
    }
    drops.add(new ItemStack(Items.BOWL));
    return drops;
  }

  @Override
  public FluidState getFluidState(final BlockState state) {
    return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
  }

  @Override
  public VoxelShape getShape(
      final BlockState pState,
      final BlockGetter pLevel,
      final BlockPos pPos,
      final CollisionContext pContext) {
    return BOX;
  }
}
