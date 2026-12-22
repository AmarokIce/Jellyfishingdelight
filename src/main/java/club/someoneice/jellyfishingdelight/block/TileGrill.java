package club.someoneice.jellyfishingdelight.block;

import club.someoneice.jellyfishingdelight.core.TileList;
import com.google.common.collect.Sets;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class TileGrill extends BlockEntity {
  public static final Set<TileGrill> GRILLS = Sets.newHashSet();
  public final ItemStackHandler container = new ItemStackHandler(6);

  @OnlyIn(Dist.CLIENT)
  public final float[] animationTick = new float[6];

  private final CampfireCookingRecipe[] recipes = new CampfireCookingRecipe[6];
  private final int[] cookingTimes = new int[6];
  private boolean canCooking = true;

  public TileGrill(final BlockPos pPos, final BlockState pBlockState) {
    super(TileList.GRILL.get(), pPos, pBlockState);
    Arrays.fill(animationTick, 0);
  }

  public static void renderTick(final TileGrill tile) {
    int counter = 0;
    for (int i = 0; i < 6; i++) {
      final float tick = tile.animationTick[i];
      if (tick <= 0) {
        continue;
      }

      final float v = 1 - tick;

      if ((tile.animationTick[i] = Math.max(tick - 0.01f, 0.0f)) == 0.0f) {
        counter++;
      }
    }

    if (counter == 6) {
      GRILLS.remove(tile);
    }
  }

  @SuppressWarnings("unused")
  public static void cookingTick(final Level world, final BlockPos pos, final BlockState state, final TileGrill tile) {
    if (!tile.canCooking()) {
      if (tile.canCooking) {
        tile.canCooking = false;
        tile.cleanAndPopAllItems();
      }
      return;
    }

    tile.canCooking = true;
    final var flag = world.getFluidState(pos.above()).is(FluidTags.WATER);

    for (int i = 0; i < 6; i++) {
      final ItemStack item = tile.container.getStackInSlot(i).copy();
      if (item.isEmpty()) {
        continue;
      }

      CampfireCookingRecipe recipe = tile.recipes[i];
      if (Objects.isNull(recipe)) {
        final CampfireCookingRecipe recipeTemp = TileGrill.getRecipe(world, item);
        recipe = tile.recipes[i] = Objects.requireNonNull(recipeTemp);
      }

      final int totalCookingTime = Mth.floor(recipe.getCookingTime() * (flag ? 0.7 : 1.0));
      if (++tile.cookingTimes[i] >= totalCookingTime) {
        tile.cookingTimes[i] = 0;
        tile.container.setStackInSlot(i, ItemStack.EMPTY);
        tile.send();

        final ItemStack result = recipe.getResultItem(world.registryAccess()).copy();
        final ItemEntity entity = new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, result);
        world.addFreshEntity(entity);
        tile.recipes[i] = null;
      }
    }
  }

  public static void onRenderTick(final TickEvent.RenderTickEvent event) {
    if (GRILLS.isEmpty()) {
      return;
    }

    GRILLS.forEach(TileGrill::renderTick);
  }

  @Nullable
  private static CampfireCookingRecipe getRecipe(final Level world, final ItemStack item) {
    final Optional<CampfireCookingRecipe> recipe =
        world.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, new SimpleContainer(item), world);
    return recipe.orElse(null);
  }

  private void cleanAndPopAllItems() {
    for (int i = 0; i < 6; i++) {
      final ItemStack item = this.container.getStackInSlot(i);
      if (item.isEmpty()) {
        continue;
      }

      assert Objects.nonNull(this.level);
      final BlockPos pos = this.getBlockPos();
      final ItemEntity entity =
          new ItemEntity(this.level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, item.copy());
      this.level.addFreshEntity(entity);
      this.container.setStackInSlot(i, ItemStack.EMPTY);
    }
    this.send();
  }

  public boolean canPut(final Level world, final ItemStack item) {
    return Objects.nonNull(getRecipe(world, item)) && this.canCooking();
  }

  @Override
  protected void saveAdditional(@NotNull final CompoundTag nbt) {
    nbt.put("container", container.serializeNBT());
    nbt.putIntArray("cookingTime", cookingTimes);

    super.saveAdditional(nbt);
  }

  @Override
  public void load(@NotNull final CompoundTag nbt) {
    super.load(nbt);

    this.container.deserializeNBT(nbt.getCompound("container"));
    System.arraycopy(this.cookingTimes, 0, nbt.getIntArray("cookingTime"), 0, 6);
  }

  @Override
  public Packet<ClientGamePacketListener> getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  @Override
  public @NotNull CompoundTag getUpdateTag() {
    final var nbt = super.getUpdateTag();
    this.saveAdditional(nbt);
    return nbt;
  }

  @Override
  public void handleUpdateTag(final CompoundTag tag) {
    super.handleUpdateTag(tag);
  }

  @Override
  public @NotNull <T> LazyOptional<T> getCapability(@NotNull final Capability<T> cap) {
    return super.getCapability(cap);
  }

  private boolean canCooking() {
    if (!this.hasLevel()) {
      return false;
    }
    final Level world = this.level;
    assert world != null;

    final BlockPos abovePos = this.getBlockPos().above();
    return world.getBlockState(abovePos).isAir() || world.getBlockState(abovePos).is(Blocks.WATER);
  }

  public boolean putItem(final ItemStack item, final boolean shouldShrink) {
    for (int i = 0; i < this.container.getSlots(); i++) {
      final var it = this.container.getStackInSlot(i);
      if (it.isEmpty()) {
        this.container.setStackInSlot(i, item.copyWithCount(1));
        if (shouldShrink) {
          item.shrink(1);
        }

        send();
        return true;
      }
    }

    return false;
  }

  private void send() {
    if (!this.hasLevel()) {
      return;
    }

    assert this.level != null;
    if (this.level.isClientSide) {
      return;
    }

    this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
    ((ServerLevel) this.level).players().forEach(it -> it.connection.send(this.getUpdatePacket()));
  }
}
