package io.github.xiaolinwqiang.createpoweredsmelting.register;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class ModTags {

    public static class Items {

        /** Anything the casting table accepts in its mold slot. */
        public static final TagKey<Item> CASTING_MOLDS = tag("casting_molds");

        private static TagKey<Item> tag(String name) {
            return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(
                    CreatePoweredSmelting.MODID, name));
        }
    }
}
