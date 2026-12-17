package it.axonos.core.util;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;


public final class AxonRegistryHelper {

    private AxonRegistryHelper() {
    }


    @Nullable
    public static ResourceLocation parseId(@Nullable String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return ResourceLocation.tryParse(id.trim());
    }


    public static ResourceLocation itemId(Item item) {
        return BuiltInRegistries.ITEM.getKey(item);
    }


    public static Optional<Item> item(@Nullable ResourceLocation id) {
        if (id == null) {
            return Optional.empty();
        }
        return BuiltInRegistries.ITEM.getOptional(id).filter(item -> item != Items.AIR);
    }


    public static Optional<Item> item(@Nullable String id) {
        return item(parseId(id));
    }


    public static Stream<Item> allItems() {
        return BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR);
    }


    public static TagKey<Item> itemTag(ResourceLocation id) {
        return TagKey.create(Registries.ITEM, id);
    }


    public static List<TagKey<Item>> tagsOf(ItemStack stack) {
        return stack.getTags().sorted(TAG_ORDER).toList();
    }


    public static List<Item> tagItems(TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getTag(tag)
            .map(set -> set.stream().map(Holder::value).toList())
            .orElse(List.of());
    }


    public static List<TagKey<Item>> allItemTags() {
        return BuiltInRegistries.ITEM.getTags().map(pair -> pair.getFirst()).sorted(TAG_ORDER).toList();
    }


    public static boolean tagHasItems(TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getTag(tag).map(HolderSet.ListBacked::size).orElse(0) > 0;
    }


    @Nullable
    public static ResourceLocation recipeTypeId(RecipeType<?> type) {
        return BuiltInRegistries.RECIPE_TYPE.getKey(type);
    }


    @Nullable
    public static ResourceLocation recipeSerializerId(RecipeSerializer<?> serializer) {
        return BuiltInRegistries.RECIPE_SERIALIZER.getKey(serializer);
    }


    public static boolean hasRecipeSerializer(@Nullable String id) {
        ResourceLocation rl = parseId(id);
        return rl != null && BuiltInRegistries.RECIPE_SERIALIZER.containsKey(rl);
    }


    public static Optional<Fluid> fluid(@Nullable String id) {
        ResourceLocation rl = parseId(id);
        return rl == null ? Optional.empty() : BuiltInRegistries.FLUID.getOptional(rl).filter(fluid -> fluid != Fluids.EMPTY);
    }


    public static ResourceLocation fluidId(Fluid fluid) {
        return BuiltInRegistries.FLUID.getKey(fluid);
    }


    public static List<Fluid> sourceFluids() {
        return BuiltInRegistries.FLUID.stream().filter(fluid -> fluid != Fluids.EMPTY && fluid.isSource(fluid.defaultFluidState())).toList();
    }


    public static List<Fluid> fluidTagContents(ResourceLocation tag) {
        return BuiltInRegistries.FLUID.getTag(TagKey.create(Registries.FLUID, tag))
            .map(set -> set.stream().map(Holder::value).toList())
            .orElse(List.of());
    }


    public static ItemStack fluidIcon(Fluid fluid) {
        Item bucket = fluid.getBucket();
        return bucket == null || bucket == Items.AIR ? ItemStack.EMPTY : new ItemStack(bucket);
    }


    public static final Comparator<TagKey<Item>> TAG_ORDER = Comparator
        .comparing((TagKey<Item> tag) -> !"c".equals(tag.location().getNamespace()))
        .thenComparing(tag -> tag.location().toString());
}
