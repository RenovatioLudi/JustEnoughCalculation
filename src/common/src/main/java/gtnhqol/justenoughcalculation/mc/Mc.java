package gtnhqol.justenoughcalculation.mc;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import com.google.gson.JsonElement;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
//#if >=26.1.2
import net.minecraft.resources.Identifier;
//#else
import net.minecraft.resources.ResourceLocation;
//#endif
//#if 1.20.1
import com.google.gson.JsonPrimitive;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
//#else
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
//#endif

/** The parts of items, fluids and tags that differ between Minecraft versions. */
public final class Mc {

    private Mc() {
    }

    // ---- ids ----

    public static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    public static String id(Fluid fluid) {
        return BuiltInRegistries.FLUID.getKey(fluid).toString();
    }

    public static String namespace(String id) {
        int i = id.indexOf(':');
        return i < 0 ? "minecraft" : id.substring(0, i);
    }

    public static Item item(String id) {
        //#if >=26.1.2
        Identifier key = Identifier.tryParse(id);
        //#else
        ResourceLocation key = ResourceLocation.tryParse(id);
        //#endif
        return key == null ? null : BuiltInRegistries.ITEM.getOptional(key).orElse(null);
    }

    public static Fluid fluid(String id) {
        //#if >=26.1.2
        Identifier key = Identifier.tryParse(id);
        //#else
        ResourceLocation key = ResourceLocation.tryParse(id);
        //#endif
        return key == null ? null : BuiltInRegistries.FLUID.getOptional(key).orElse(null);
    }

    // ---- item data: 1.7.10's metadata is the damage value, its NBT is the rest of the stack's data ----

    public static int meta(ItemStack stack) {
        return stack.getDamageValue();
    }

    //#if 1.20.1
    public static JsonElement data(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return null;
        CompoundTag copy = tag.copy();
        copy.remove("Damage");
        return copy.isEmpty() ? null : new JsonPrimitive(copy.toString());
    }

    public static ItemStack stack(Item item, int meta, JsonElement data) {
        ItemStack stack = new ItemStack(item, 1);
        if (data != null && data.isJsonPrimitive()) {
            try {
                stack.setTag(TagParser.parseTag(data.getAsString()));
            } catch (Exception e) {
                // the stack keeps no data
            }
        }
        if (meta != 0) stack.setDamageValue(meta);
        return stack;
    }
    //#else
    private static DynamicOps<JsonElement> ops() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? JsonOps.INSTANCE : mc.level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
    }

    public static JsonElement data(ItemStack stack) {
        DataComponentPatch patch = stack.getComponentsPatch().forget(type -> type == DataComponents.DAMAGE);
        if (patch.isEmpty()) return null;
        return DataComponentPatch.CODEC.encodeStart(ops(), patch).result().orElse(null);
    }

    public static ItemStack stack(Item item, int meta, JsonElement data) {
        ItemStack stack = new ItemStack(item, 1);
        if (data != null) DataComponentPatch.CODEC.parse(ops(), data).result().ifPresent(stack::applyComponents);
        if (meta != 0) stack.setDamageValue(meta);
        return stack;
    }
    //#endif

    // ---- fluid data, which 1.7.10 kept as the FluidStack's tag ----

    //#if 1.20.1
    public static JsonElement fluidData(CompoundTag tag) {
        return tag == null || tag.isEmpty() ? null : new JsonPrimitive(tag.toString());
    }

    public static CompoundTag fluidTag(JsonElement data) {
        if (data == null || !data.isJsonPrimitive()) return null;
        try {
            return TagParser.parseTag(data.getAsString());
        } catch (Exception e) {
            return null; // the fluid keeps no data
        }
    }
    //#else
    public static JsonElement fluidData(DataComponentPatch patch) {
        return patch.isEmpty() ? null : DataComponentPatch.CODEC.encodeStart(ops(), patch).result().orElse(null);
    }

    public static DataComponentPatch fluidPatch(JsonElement data) {
        if (data == null) return DataComponentPatch.EMPTY;
        return DataComponentPatch.CODEC.parse(ops(), data).result().orElse(DataComponentPatch.EMPTY);
    }
    //#endif

    // ---- tags, which took the ore dictionary's place ----

    /** The ids of the item's tags, in id order. */
    public static List<String> tags(ItemStack stack) {
        return stack.getItem().builtInRegistryHolder().tags()
            .map(t -> t.location().toString())
            .sorted()
            .collect(Collectors.toList());
    }

    public static List<ItemStack> tagEntries(String tag) {
        //#if >=26.1.2
        Identifier key = Identifier.tryParse(tag);
        //#else
        ResourceLocation key = ResourceLocation.tryParse(tag);
        //#endif
        List<ItemStack> ret = new ArrayList<>();
        if (key == null) return ret;
        for (Holder<Item> h : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, key)))
            ret.add(new ItemStack(h.value()));
        return ret;
    }

    public static List<String> tagNames() {
        //#if <=1.21.1
        return BuiltInRegistries.ITEM.getTagNames()
            .map(k -> k.location().toString())
            .sorted()
            .collect(Collectors.toList());
        //#else
        return BuiltInRegistries.ITEM.getTags()
            .map(set -> set.key().location().toString())
            .sorted()
            .collect(Collectors.toList());
        //#endif
    }
}
