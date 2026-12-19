package club.someoneice.jellyfishingdelight.block;

import blueduck.jellyfishing.registry.ModItems;
import club.someoneice.jellyfishingdelight.core.RendererGrill;
import club.someoneice.jellyfishingdelight.core.TileList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix2f;
import org.joml.Vector2f;
import org.joml.Vector3d;
import vectorwing.farmersdelight.common.registry.ModSounds;

@SuppressWarnings("all")
public final class BlockGrill extends BaseEntityBlock {
  public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

  public BlockGrill() {
    super(Properties.copy(Blocks.IRON_BLOCK).strength(0.2f).requiresCorrectToolForDrops());
    this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.NORTH));
  }

  private static void handleClient(
      final BlockState state, final Player player, final Level world, final TileGrill tile, final BlockHitResult hit) {
    final ItemStack item = player.getMainHandItem();
    if (!item.is(ModItems.SPATULA.get()) && !item.is(ModItems.GOLDEN_SPATULA.get())) {
      return;
    }

    final Direction direction = state.getValue(BlockGrill.FACING);
    final BlockPos pos = hit.getBlockPos();
    final Vec3 location = hit.getLocation();
    final Direction right = direction.getCounterClockWise();
    final Direction forward = direction.getOpposite();

    final double dx = Mth.clamp(location.x - pos.getX(), 0.0, 1.0) - 0.5;
    final double dz = Mth.clamp(location.z - pos.getZ(), 0.0, 1.0) - 0.5;

    final double u = Mth.clamp(0.5 + dx * right.getStepX() + dz * right.getStepZ(), 0.0, 1.0);
    final double v = Mth.clamp(0.5 + dx * forward.getStepX() + dz * forward.getStepZ(), 0.0, 1.0);
    final int col = Mth.clamp(Mth.floor(u * 3.0), 0, 2);
    final int depthHalf = Mth.clamp(Mth.floor(v * 2.0), 0, 1);
    final int row = 1 - depthHalf;
    final int index = row * 3 + col;

    final float animTick = tile.animationTick[index];
    if (animTick > 0.0f) {
      return;
    }

    tile.animationTick[index] = 1.0f;
    TileGrill.GRILLS.add(tile);
  }

  @Override
  public InteractionResult use(
      BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHit) {
    if (pHit.getDirection() != Direction.UP) {
      return InteractionResult.CONSUME;
    }

    if (!(pLevel.getBlockEntity(pPos) instanceof TileGrill tile)) {
      return InteractionResult.FAIL;
    }

    if (pLevel.isClientSide()) {
      BlockGrill.handleClient(pState, pPlayer, pLevel, tile, pHit);
      return InteractionResult.SUCCESS;
    }

    var item = pPlayer.getItemInHand(pHand);
    if (!tile.canPut(pLevel, item) || !tile.putItem(item, !pPlayer.isCreative())) {
      return InteractionResult.FAIL;
    }

    pLevel.playSound(null, pPos, ModSounds.BLOCK_SKILLET_ADD_FOOD.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
    return InteractionResult.SUCCESS;
  }

  @Override
  public boolean onDestroyedByPlayer(
      BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
    if (!(level.getBlockEntity(pos) instanceof TileGrill tile)) {
      return true;
    }

    final List<ItemStack> drops = new ArrayList<>();
    for (int i = 0; i < tile.container.getSlots(); i++) {
      drops.add(tile.container.extractItem(i, 1, false).copyAndClear());
    }

    if (player.getMainHandItem().getItem() instanceof PickaxeItem pickaxeItem) {
      if (pickaxeItem.getTier().getLevel() >= 1) {
        drops.add(this.asItem().getDefaultInstance());
      }
    }

    drops.stream()
        .map(it -> new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, it))
        .forEach(level::addFreshEntity);

    return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
  }

  @Override
  public void animateTick(
      final BlockState state, final Level world, final BlockPos blockPos, final RandomSource random) {
    if (!(world.getBlockEntity(blockPos) instanceof TileGrill tile)) {
      return;
    }

    boolean flag = false;

    final boolean inWater = world.getBlockState(blockPos.above()).getFluidState().is(Fluids.WATER);
    final Direction direction = state.getValue(BlockGrill.FACING);
    final Matrix2f matrix = new Matrix2f().rotate((float) Math.toRadians(-direction.toYRot()));

    for (int i = 0; i < 6; i++) {
      final boolean isEmpty = tile.container.getStackInSlot(i).isEmpty();
      if (isEmpty || random.nextDouble() < 0.25) {
        continue;
      }

      final Vector3d pos = new Vector3d(blockPos.getX(), blockPos.getY(), blockPos.getZ());
      final Vector2f offset = new Vector2f(RendererGrill.OFFSETS[i]);
      if (direction.get2DDataValue() % 2 == 0) {
        offset.set(-offset.x, -offset.y);
      }

      matrix.transform(offset);
      pos.add(0.5, 1.02, 0.5);
      pos.add(offset.x(), 0.0, offset.y());

      final double motionY = random.nextBoolean() ? 0.015 : 0.005;
      final ParticleOptions particle = inWater ? ParticleTypes.BUBBLE : ParticleTypes.SMOKE;
      world.addParticle(particle, pos.x(), pos.y(), pos.z(), 0.0, motionY, 0.0);

      flag = true;
    }

    if (!flag) {
      return;
    }

    final double x = blockPos.getX() + (double) 0.5F;
    final double y = blockPos.getY();
    final double z = blockPos.getZ() + (double) 0.5F;
    if (random.nextInt(10) == 0) {
      world.playLocalSound(
          x,
          y,
          z,
          (SoundEvent) ModSounds.BLOCK_SKILLET_SIZZLE.get(),
          SoundSource.BLOCKS,
          0.4F,
          random.nextFloat() * 0.2F + 0.9F,
          false);
    }
  }

  @Override
  public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
    return new TileGrill(blockPos, blockState);
  }

  @Override
  public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(
      Level pLevel, BlockState pState, BlockEntityType<T> pBlockEntityType) {
    return createTickerHelper(pBlockEntityType, TileList.GRILL.get(), TileGrill::cookingTick);
    //    return pLevel.isClientSide
    //      ? createTickerHelper(pBlockEntityType, TileList.GRILL.get(), TileGrill::clientTick)
    //      : createTickerHelper(pBlockEntityType, TileList.GRILL.get(), TileGrill::cookingTick);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    super.createBlockStateDefinition(builder);
    builder.add(FACING);
  }

  @Override
  public BlockState rotate(BlockState pState, Rotation pRot) {
    return pState.setValue(FACING, pRot.rotate(pState.getValue(FACING)));
  }

  @Override
  public BlockState mirror(BlockState pState, Mirror pMirror) {
    return pState.rotate(pMirror.getRotation(pState.getValue(FACING)));
  }

  @Override
  public RenderShape getRenderShape(BlockState pState) {
    return RenderShape.MODEL;
  }
}
