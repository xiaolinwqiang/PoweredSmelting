package io.github.xiaolinwqiang.createpoweredsmelting.infrastructure.client;

import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.xiaolinwqiang.createpoweredsmelting.content.casting.CastingTableBlockEntity;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/** Displays the actual mold, stored fluid and finished cast above the static tray. */
public class CastingTableRenderer extends SafeBlockEntityRenderer<CastingTableBlockEntity> {

    private final ItemRenderer itemRenderer;

    public CastingTableRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    @Override
    protected void renderSafe(CastingTableBlockEntity be, float partialTicks, PoseStack ms,
                              MultiBufferSource buffer, int light, int overlay) {
        if (be.getLevel() == null)
            return;
        // Fluid first: the mold and the finished cast sit above/inside it, so draw them after.
        FluidStack fluid = be.getStoredFluid();
        float ratio = Mth.clamp(be.getFillRatio(), 0, 1);
        if (!fluid.isEmpty() && ratio > 0) {
            float top = (10.5F + 1.25F * ratio) / 16F;
            NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid,
                    3F / 16F, 10.25F / 16F, 3F / 16F, 13F / 16F, top, 13F / 16F,
                    buffer, ms, light, false, true);
        }
        // A generated item is one model pixel thick before scaling.
        float surface = CastingTableBlockEntity.CONTACT_HEIGHT;
        renderItem(be, be.getMold(), surface - 0.3125F / 16F, 0.625F, ms, buffer, light, overlay);
        if (!be.getOutput().isEmpty() && be.getLevel().getBlockEntity(be.getBlockPos().above(2))
                instanceof MechanicalPressBlockEntity press
                && press.getPressingBehaviour().getRenderedHeadOffset(partialTicks)
                    > CastingTableBlockEntity.PRESS_TRAVEL - 0.5F / 16F)
            return;
        renderItem(be, be.getOutput(), surface + 0.25F / 16F, 0.5F, ms, buffer, light, overlay);
    }

    private void renderItem(CastingTableBlockEntity be, ItemStack stack, float height, float scale,
                            PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        if (stack.isEmpty())
            return;
        ms.pushPose();
        ms.translate(0.5, height, 0.5);
        ms.mulPose(Axis.XP.rotationDegrees(90));
        ms.scale(scale, scale, scale);
        itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay,
                ms, buffer, be.getLevel(), (int) be.getBlockPos().asLong());
        ms.popPose();
    }
}
