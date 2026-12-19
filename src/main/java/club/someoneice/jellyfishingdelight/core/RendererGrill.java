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
import org.joml.Vector2f;
import vectorwing.farmersdelight.common.block.StoveBlock;

public final class RendererGrill implements BlockEntityRenderer<TileGrill>, BlockEntityRendererProvider<TileGrill> {
  public static final Vector2f[] OFFSETS = {
    new Vector2f(0.3F, 0.2F),
    new Vector2f(0.0F, 0.2F),
    new Vector2f(-0.3F, 0.2F),
    new Vector2f(0.3F, -0.2F),
    new Vector2f(0.0F, -0.2F),
    new Vector2f(-0.3F, -0.2F)
  };

  private final NonNullList<ItemStack> items = NonNullList.withSize(6, ItemStack.EMPTY);

  public RendererGrill(final BlockEntityRendererProvider.Context context) {}

  private static float inAndOut(final float v) {
    return (float) (16f * Math.pow(v, 2) * Math.pow(v - 1, 2));
  }

  private static float interIn(final float v) {
    return (float) (Math.pow(-2 + v, 2) * Math.pow(v, 2));
  }

  private static void onAnimate(final int index, final TileGrill tile, final PoseStack poseStack) {
    final float v = 1 - tile.animationTick[index];

    final float height = 1f;
    final float angle = 360f;

    final float interRot = interIn(v);
    final float interMov = inAndOut(v);
    poseStack.translate(0.0f, 0.0f, -(height * interMov));
    poseStack.mulPose(Axis.XP.rotationDegrees(angle * interRot));
  }

  @Override
  public void render(
      final TileGrill tile,
      final float v,
      final PoseStack poseStack,
      final MultiBufferSource multiBufferSource,
      final int i,
      final int i1) {
    for (int i2 = 0; i2 < tile.container.getSlots(); i2++) {
      final ItemStack itemStack = tile.container.getStackInSlot(i2);
      items.set(i2, itemStack);
    }

    final Direction direction = tile.getBlockState().getValue(StoveBlock.FACING).getOpposite();

    for (int it = 0; it < items.size(); it++) {
      final ItemStack itemStack = items.get(it);
      if (itemStack.isEmpty()) {
        continue;
      }
      final float f = -direction.toYRot();
      final Vector2f itemOffset = OFFSETS[it];

      poseStack.pushPose();
      {
        poseStack.translate(0.5F, 1.02, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(f));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.translate(itemOffset.x, itemOffset.y, 0.0F);
        poseStack.scale(0.375F, 0.375F, 0.375F);
        RendererGrill.onAnimate(it, tile, poseStack);
        if (tile.getLevel() != null) {
          Minecraft.getInstance()
              .getItemRenderer()
              .renderStatic(
                  itemStack,
                  ItemDisplayContext.FIXED,
                  LevelRenderer.getLightColor(tile.getLevel(), tile.getBlockPos().above()),
                  i1,
                  poseStack,
                  multiBufferSource,
                  tile.getLevel(),
                  (int) (tile.getBlockPos().asLong() + i));
        }
      }
      poseStack.popPose();
    }
  }

  @Override
  public BlockEntityRenderer<TileGrill> create(final Context context) {
    return this;
  }
}
