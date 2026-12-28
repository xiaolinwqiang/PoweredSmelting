package io.github.xiaolinwqiang.createpoweredsmelting.infrastructure.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.xiaolinwqiang.createpoweredsmelting.content.crucible.PoweredCrucibleBlock;
import io.github.xiaolinwqiang.createpoweredsmelting.content.crucible.PoweredCrucibleBlockEntity;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Draws the two things the block model cannot: the spinning half shaft on the back face, and the
 * molten metal sitting in the bowl.
 *
 * <p>Deliberately does not call {@code super.renderSafe}: the base class renders a full shaft
 * straight through the block, which is not what a shafted machine wants. The half shaft call is
 * the same one Create's own encased fan makes.
 */
public class PoweredCrucibleRenderer extends KineticBlockEntityRenderer<PoweredCrucibleBlockEntity> {

    /**
     * The bowl's inner cavity in block units, straight off the model's walls: floor at y=3, walls up
     * to y=14, interior x 3..13 and z 3..13.
     *
     * <p>The pool covers the whole cavity even though the shaft housing (x 5..11, y 3..12, z 8..13)
     * stands in the back of it. That is deliberate: the housing is a closed opaque box whose top
     * face sits above the surface, so it hides the part of the surface that runs through it, and
     * the pool's own faces all land on the bowl's inner walls rather than on any housing face, so
     * nothing z-fights. Do not shrink this back to the open front strip -- that was the bug where
     * the crucible looked half full no matter how much was in it.
     */
    private static final float POOL_MIN_X = 3F / 16F;
    private static final float POOL_MAX_X = 13F / 16F;
    private static final float POOL_MIN_Z = 3F / 16F;
    private static final float POOL_MAX_Z = 13F / 16F;
    /** One pixel above the base's top face, so the fluid does not z-fight with the bowl floor. */
    private static final float POOL_FLOOR = 4F / 16F;
    /** One pixel under the wall top, and above the housing top at 12, so a full bowl submerges it. */
    private static final float POOL_FULL = 13F / 16F;

    /**
     * The tank holds 4000 mB, so one ingot is 3.6% of it and the honest surface would sit a third
     * of a pixel above the floor -- a level nobody can see, which reads as "the fluid never rises".
     * The height stays proportional to the tank; this is only a floor, so that a non-empty tank is
     * never invisible. Same trade as the fluid colours' brightness floor: a stated display choice,
     * not a claim about the volume.
     */
    private static final float POOL_MIN_FILM = 1F / 16F;

    public PoweredCrucibleRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(PoweredCrucibleBlockEntity be, float partialTicks, PoseStack ms,
                              MultiBufferSource buffer, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null)
            return;
        BlockState state = be.getBlockState();
        Direction shaftFace = state.getValue(PoweredCrucibleBlock.HORIZONTAL_FACING).getOpposite();

        // partialFacing puts SHAFT_HALF in the half of the block pointing at the direction given,
        // so passing the shaft face lands it on the back.
        SuperByteBuffer shaft = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, shaftFace);
        int shaftLight = LevelRenderer.getLightColor(level, be.getBlockPos().relative(shaftFace));
        standardKineticRotationTransform(shaft, be, shaftLight)
                .renderInto(ms, buffer.getBuffer(RenderType.solid()));

        renderFluid(be, buffer, ms, light);
    }

    private void renderFluid(PoweredCrucibleBlockEntity be, MultiBufferSource buffer, PoseStack ms, int light) {
        java.util.List<FluidStack> stored = be.getStoredFluids();
        int capacity = be.getTankCapacity();
        if (stored.isEmpty() || capacity <= 0)
            return;
        float cursor = POOL_FLOOR;
        float range = POOL_FULL - POOL_FLOOR;
        for (FluidStack fluid : stored) {
            if (fluid.isEmpty() || cursor >= POOL_FULL)
                continue;
            float slice = Math.max(POOL_MIN_FILM, range * fluid.getAmount() / (float) capacity);
            float top = Math.min(POOL_FULL, cursor + slice);
            if (top <= cursor)
                continue;
            // Each material gets its own horizontal layer; the top of the stack is total fill.
            NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid,
                    POOL_MIN_X, cursor, POOL_MIN_Z, POOL_MAX_X, top, POOL_MAX_Z,
                    buffer, ms, light, false, true);
            cursor = top;
        }
    }
}
