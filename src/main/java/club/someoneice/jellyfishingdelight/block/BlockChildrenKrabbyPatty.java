package club.someoneice.jellyfishingdelight.block;

import club.someoneice.jellyfishingdelight.core.ItemList;
import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BlockChildrenKrabbyPatty extends Block implements SimpleWaterloggedBlock {
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

  private static final VoxelShape BOX = box(5, 0, 5, 11, 7, 11);

  public BlockChildrenKrabbyPatty() {
    super(Properties.copy(Blocks.CAKE).noOcclusion().strength(0.1f));
    this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false));
  }

  @Override
  public VoxelShape getShape(
      final BlockState state, final BlockGetter world, final BlockPos pos, final CollisionContext context) {
    return BOX;
  }

  @Override
  public List<ItemStack> getDrops(final BlockState pState, final Builder pParams) {
    return Lists.newArrayList(this.asItem().getDefaultInstance());
  }

  @Override
  public ItemStack getCloneItemStack(
      final BlockState state,
      final HitResult target,
      final BlockGetter level,
      final BlockPos pos,
      final Player player) {
    return this.asItem().getDefaultInstance();
  }

  @Override
  public Item asItem() {
    return ItemList.CHILDREN_KRABBY_PATTY.get().asItem();
  }

  @Override
  public BlockState getStateForPlacement(final BlockPlaceContext context) {
    final Level level = context.getLevel();
    final FluidState fluid = level.getFluidState(context.getClickedPos());
    return this.defaultBlockState()
        .setValue(FACING, context.getHorizontalDirection().getOpposite())
        .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
  }

  @Override
  protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
    super.createBlockStateDefinition(builder);
    builder.add(FACING, WATERLOGGED);
  }

  @Override
  public FluidState getFluidState(final BlockState state) {
    return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
  }

  @Override
  public BlockState rotate(final BlockState pState, final Rotation pRot) {
    return pState.setValue(FACING, pRot.rotate(pState.getValue(FACING)));
  }

  @Override
  public BlockState mirror(final BlockState pState, final Mirror pMirror) {
    return pState.rotate(pMirror.getRotation(pState.getValue(FACING)));
  }
}
