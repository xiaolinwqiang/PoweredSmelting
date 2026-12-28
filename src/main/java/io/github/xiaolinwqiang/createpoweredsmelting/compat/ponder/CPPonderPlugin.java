package io.github.xiaolinwqiang.createpoweredsmelting.compat.ponder;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModBlocks;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import com.tterrag.registrate.util.entry.RegistryEntry;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class CPPonderPlugin implements PonderPlugin {

    @Override
    public String getModId() {
        return CreatePoweredSmelting.MODID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        PonderSceneRegistrationHelper<RegistryEntry<?, ?>> HELPER = helper.withKeyFunction(RegistryEntry::getId);

        // The scene id doubles as the lang key segment: createpoweredsmelting.ponder.<id>.*
        HELPER.forComponents(ModBlocks.POWERED_CRUCIBLE)
                .addStoryBoard("powered_crucible", CPScenes::poweredCrucible);
        HELPER.forComponents(ModBlocks.CASTING_TABLE)
                .addStoryBoard("casting_table", CPScenes::castingTable);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        PonderTagRegistrationHelper<RegistryEntry<?, ?>> TAG_HELPER = helper.withKeyFunction(RegistryEntry::getId);

        TAG_HELPER.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES)
                .add(ModBlocks.POWERED_CRUCIBLE);
        TAG_HELPER.addToTag(AllCreatePonderTags.FLUIDS)
                .add(ModBlocks.CASTING_TABLE);
    }
}
