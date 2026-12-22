package club.someoneice.jellyfishingdelight.item;

import club.someoneice.jellyfishingdelight.block.BlockFishTank;
import club.someoneice.jellyfishingdelight.core.BlockList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

public final class ItemFishTank extends BlockItem {
  private final BlockFishTank.TankType type;

  public ItemFishTank() {
    super(BlockList.FISH_TANK.get(), new Properties());
    this.type = BlockFishTank.TankType.IRON;
  }

  public ItemFishTank(final BlockFishTank.TankType type) {
    super(BlockList.FISH_TANK.get(), new Properties());
    this.type = type;
  }

  @Override
  protected boolean canPlace(final BlockPlaceContext pContext, final BlockState pState) {
    if (!super.canPlace(pContext, pState)) {
      return false;
    }

    final BlockPos pos = pContext.getClickedPos();
    final Direction facing = pState.getValue(BlockFishTank.FACING);
    final BlockPos neighborPos = pos.relative(facing.getCounterClockWise());

    return pContext.getLevel().getBlockState(neighborPos).canBeReplaced();
  }

  @Override
  protected boolean placeBlock(final BlockPlaceContext pContext, final BlockState pState) {
    return super.placeBlock(pContext, pState.setValue(BlockFishTank.TANK_TYPE, this.type));
  }

  @Override
  public String getDescriptionId() {
    return this.getOrCreateDescriptionId();
  }
}
