package club.someoneice.jellyfishingdelight.block;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import javax.annotation.CheckForNull;
import javax.annotation.Nonnull;

import club.someoneice.jellyfishingdelight.core.ItemList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BlockFishTank extends Block implements SimpleWaterloggedBlock {
  public static final EnumProperty<TankType> TANK_TYPE = EnumProperty.create("tank_type", TankType.class);
  public static final BooleanProperty LEFT = BooleanProperty.create("left");
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  public static final DirectionProperty FACING = DirectionProperty.create("facing", Direction.Plane.HORIZONTAL);

  public static final VoxelShape BOTTOM = box(0, 0, 0, 16, 1, 16);

  public static final VoxelShape BASE_0 = box(0, 0, 15, 16, 16, 16);
  public static final VoxelShape BASE_1 = box(0, 0, 0, 1, 16, 16);
  public static final VoxelShape BASE_2 = box(0, 0, 0, 16, 16, 1);
  public static final VoxelShape BASE_3 = box(15, 0, 0, 16, 16, 16);

  public static final VoxelShape[] BOX = {BASE_0, BASE_1, BASE_2, BASE_3};

  public BlockFishTank() {
    super(Properties.copy(Blocks.GLASS).noOcclusion().strength(1.5f));
    this.registerDefaultState(
        this.defaultBlockState()
            .setValue(FACING, Direction.NORTH)
            .setValue(LEFT, true)
            .setValue(TANK_TYPE, TankType.IRON)
            .setValue(WATERLOGGED, true));
  }

  @CheckForNull
  private static TankType getTypeByItemStack(final ItemStack stack) {
    if (stack.is(Items.BAMBOO)) {
      return TankType.BAMBOO;
    } else if (stack.is(ItemTags.PLANKS)) {
      return TankType.WOODEN;
    } else if (stack.is(Items.COPPER_INGOT)) {
      return TankType.COPPER;
    } else if (stack.is(Items.IRON_INGOT)) {
      return TankType.IRON;
    }

    return null;
  }

  @Override
  public InteractionResult use(
      final BlockState state,
      final Level world,
      final BlockPos blockPos,
      final Player player,
      final InteractionHand hand,
      final BlockHitResult hit) {
    if (world.isClientSide) {
      return InteractionResult.sidedSuccess(true);
    }

    final TankType tankType = getTypeByItemStack(player.getItemInHand(hand));
    if (Objects.isNull(tankType)) {
      return super.use(state, world, blockPos, player, hand, hit);
    }

    final boolean flag = state.getValue(LEFT);
    final Direction facing = state.getValue(FACING);
    final Direction neighborFacing = flag ? facing.getCounterClockWise() : facing.getClockWise();
    final BlockPos neighborPos = blockPos.relative(neighborFacing);
    final BlockState neighborState = world.getBlockState(neighborPos);

    final boolean waterLogger = state.getValue(WATERLOGGED);

    final BlockState newState = state.setValue(TANK_TYPE, tankType).setValue(WATERLOGGED, waterLogger);
    final BlockState newNeighborState = neighborState.setValue(TANK_TYPE, tankType).setValue(WATERLOGGED, waterLogger);

    world.setBlock(blockPos, newState, 2);
    world.setBlock(neighborPos, newNeighborState, 2);

    return InteractionResult.SUCCESS;
  }

  @Override
  public void onPlace(
      final BlockState state,
      final Level world,
      final BlockPos pos,
      final BlockState oldState,
      final boolean movedByPiston) {
    if (!state.getValue(LEFT)) {
      return;
    }
    final Direction facing = state.getValue(FACING);
    final BlockPos neighborPos = pos.relative(facing.getCounterClockWise());

    world.setBlock(
        neighborPos,
        this.defaultBlockState()
            .setValue(FACING, facing)
            .setValue(LEFT, false)
            .setValue(WATERLOGGED, state.getValue(WATERLOGGED))
            .setValue(TANK_TYPE, state.getValue(TANK_TYPE)),
        2);
  }

  @Override
  public void destroy(final LevelAccessor world, final BlockPos pos, final BlockState state) {
    final var flag = state.getValue(LEFT);
    final Direction facing = state.getValue(FACING);
    final var neighborPos = pos.relative(flag ? facing.getCounterClockWise() : facing.getClockWise());
    final BlockState neighborState = world.getBlockState(neighborPos);

    if (neighborState.getBlock() instanceof BlockFishTank) {
      world.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(neighborState));
      world.removeBlock(neighborPos, false);
      world.setBlock(neighborPos, Blocks.AIR.defaultBlockState(), 3);
    }
    world.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
  }

  @Override
  public List<ItemStack> getDrops(final BlockState pState, final Builder pParams) {
    final var list = super.getDrops(pState, pParams);
    if (!pState.getValue(LEFT)) {
      return Collections.emptyList();
    }

    list.add(pState.getValue(TANK_TYPE).item.get().getDefaultInstance());
    return list;
  }

  @Override
  public BlockState getStateForPlacement(final BlockPlaceContext context) {
    return this.defaultBlockState()
        .setValue(FACING, context.getHorizontalDirection().getOpposite())
        .setValue(LEFT, true)
        .setValue(TANK_TYPE, TankType.IRON)
        .setValue(WATERLOGGED, true);
  }

  @Override
  protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
    super.createBlockStateDefinition(builder);
    builder.add(FACING, TANK_TYPE, LEFT, WATERLOGGED);
  }

  @Override
  public void onBlockStateChange(
      final LevelReader world, final BlockPos pos, final BlockState oldState, final BlockState newState) {
    super.onBlockStateChange(world, pos, oldState, newState);
    assert world instanceof Level;

    final boolean flag = newState.getValue(LEFT);
    final Direction facing = newState.getValue(FACING);
    final Direction neighborFacing = flag ? facing.getCounterClockWise() : facing.getClockWise();
    final BlockPos neighborPos = pos.relative(neighborFacing);
    final BlockState neighborState = world.getBlockState(neighborPos);

    if (!(neighborState.getBlock() instanceof BlockFishTank)) {
      return;
    }

    final boolean waterLogger = newState.getValue(WATERLOGGED);
    final boolean shouldChangeNeighbor = neighborState.getValue(WATERLOGGED) != waterLogger;
    if (!shouldChangeNeighbor) {
      return;
    }
    final BlockState newNeighborState = neighborState.setValue(WATERLOGGED, waterLogger);
    ((Level) world).setBlock(neighborPos, newNeighborState, 2);
  }

  @Override
  public BlockState rotate(final BlockState pState, final Rotation pRot) {
    return pState.setValue(FACING, pRot.rotate(pState.getValue(FACING)));
  }

  @Override
  public BlockState mirror(final BlockState pState, final Mirror pMirror) {
    return pState.rotate(pMirror.getRotation(pState.getValue(FACING)));
  }

  @Override
  public FluidState getFluidState(final BlockState state) {
    return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
  }

  @Override
  public VoxelShape getShape(
      final BlockState pState, final BlockGetter pLevel, final BlockPos pPos, final CollisionContext pContext) {
    final Direction facing = pState.getValue(FACING);
    final int faceCutout =
        (pState.getValue(LEFT) ? facing.getCounterClockWise() : facing.getClockWise()).get2DDataValue();

    var copyOn = Arrays.copyOf(BOX, BOX.length);
    copyOn[faceCutout] = null;
    copyOn = Arrays.stream(copyOn).filter(Objects::nonNull).toArray(VoxelShape[]::new);

    return Shapes.or(BOTTOM, copyOn);
  }

  public enum TankType implements StringRepresentable {
    IRON(ItemList.FISH_TANK),
    WOODEN(ItemList.FISH_TANK_WOODEN),
    COPPER(ItemList.FISH_TANK_COPPER),
    BAMBOO(ItemList.FISH_TANK_SPONGE);

    final Supplier<Item> item;

    TankType(final Supplier<Item> item) {
      this.item = item;
    }

    @Override
    @Nonnull
    public String getSerializedName() {
      return this.name().toLowerCase();
    }
  }
}
