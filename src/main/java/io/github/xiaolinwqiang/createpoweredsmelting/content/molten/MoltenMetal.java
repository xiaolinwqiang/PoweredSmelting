package io.github.xiaolinwqiang.createpoweredsmelting.content.molten;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Molten metal carried by a leaked drop or a cooled lump. Stored as an id + amount rather than a
 * FluidStack so the codec needs no registry ops and survives datapack reloads.
 */
public record MoltenMetal(ResourceLocation fluid, int amount, int coolingTicks) {

    public static final Codec<MoltenMetal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("fluid").forGetter(MoltenMetal::fluid),
            Codec.INT.fieldOf("amount").forGetter(MoltenMetal::amount),
            Codec.INT.fieldOf("cooling_ticks").forGetter(MoltenMetal::coolingTicks)
    ).apply(instance, MoltenMetal::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MoltenMetal> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, MoltenMetal::fluid,
            ByteBufCodecs.VAR_INT, MoltenMetal::amount,
            ByteBufCodecs.VAR_INT, MoltenMetal::coolingTicks,
            MoltenMetal::new);

    public static MoltenMetal of(FluidStack stack, int coolingTicks) {
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        return new MoltenMetal(id, stack.getAmount(), coolingTicks);
    }

    public FluidStack toFluidStack() {
        Fluid resolved = BuiltInRegistries.FLUID.get(fluid);
        if (resolved == null)
            return FluidStack.EMPTY;
        return new FluidStack(resolved, amount);
    }

    public MoltenMetal withCoolingTicks(int ticks) {
        return new MoltenMetal(fluid, amount, ticks);
    }

    public MoltenMetal scaled(float factor) {
        return new MoltenMetal(fluid, Math.max(1, Math.round(amount * factor)), 0);
    }
}
