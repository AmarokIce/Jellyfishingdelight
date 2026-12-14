package club.someoneice.jellyfishingdelight.item;

import club.someoneice.jellyfishingdelight.block.BlockFishTank;
import club.someoneice.jellyfishingdelight.core.BlockList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

public final class ItemFishTank extends BlockItem {
  public ItemFishTank() {
    super(BlockList.FISH_TANK.get(), new Properties());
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
}
