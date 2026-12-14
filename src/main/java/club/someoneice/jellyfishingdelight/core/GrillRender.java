package club.someoneice.jellyfishingdelight.core;

import club.someoneice.jellyfishingdelight.block.TileGrill;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import vectorwing.farmersdelight.common.block.StoveBlock;

public final class GrillRender
    implements BlockEntityRenderer<TileGrill>, BlockEntityRendererProvider<TileGrill> {

  private final NonNullList<ItemStack> items = NonNullList.withSize(6, ItemStack.EMPTY);
  private final Vec2[] OFFSETS = {
    new Vec2(0.3F, 0.2F),
    new Vec2(0.0F, 0.2F),
    new Vec2(-0.3F, 0.2F),
    new Vec2(0.3F, -0.2F),
    new Vec2(0.0F, -0.2F),
    new Vec2(-0.3F, -0.2F)
  };

  public GrillRender(final BlockEntityRendererProvider.Context context) {}

  @Override
  public void render(
      final TileGrill grillTile,
      final float v,
      final PoseStack poseStack,
      final MultiBufferSource multiBufferSource,
      final int i,
      final int i1) {
    for (int i2 = 0; i2 < grillTile.container.getSlots(); i2++) {
      final ItemStack itemStack = grillTile.container.getStackInSlot(i2);
      items.set(i2, itemStack);
    }

    final Direction direction = grillTile.getBlockState().getValue(StoveBlock.FACING).getOpposite();

    for (int it = 0; it < items.size(); it++) {
      final ItemStack itemStack = items.get(it);
      if (itemStack.isEmpty()) {
        continue;
      }

      poseStack.pushPose();
      poseStack.translate(0.5F, 1.02, 0.5F);
      final float f = -direction.toYRot();
      poseStack.mulPose(Axis.YP.rotationDegrees(f));
      poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
      final Vec2 itemOffset = OFFSETS[it];
      poseStack.translate(itemOffset.x, itemOffset.y, 0.0F);
      poseStack.scale(0.375F, 0.375F, 0.375F);
      if (grillTile.getLevel() != null) {
        Minecraft.getInstance()
            .getItemRenderer()
            .renderStatic(
                itemStack,
                ItemDisplayContext.FIXED,
                LevelRenderer.getLightColor(grillTile.getLevel(), grillTile.getBlockPos().above()),
                i1,
                poseStack,
                multiBufferSource,
                grillTile.getLevel(),
                (int) (grillTile.getBlockPos().asLong() + i));
      }
      poseStack.popPose();
    }
  }

  @Override
  public BlockEntityRenderer<TileGrill> create(final Context context) {
    return this;
  }
}
