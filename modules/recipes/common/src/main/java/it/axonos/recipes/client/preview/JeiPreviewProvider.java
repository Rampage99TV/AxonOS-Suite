package it.axonos.recipes.client.preview;

import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

 
final class JeiPreviewProvider implements PreviewProvider {

     
    private record Found(IRecipeCategory<?> category, Object recipe) {
    }

    private Map<Identifier, Found> byId;
    private Map<RecipeSerializer<?>, IRecipeCategory<?>> bySerializer;
    private int categoryCount;

    @Override
    public String name() {
        return "JEI";
    }

    @Override
    public boolean supportsLive() {
        return true;
    }

    @Override
    public void invalidate() {
        byId = null;
        bySerializer = null;
    }

    @Override
    @Nullable
    public RecipePreview create(Identifier id, @Nullable RecipeHolder<?> live) {
        IJeiRuntime runtime = AxonJeiPlugin.runtime();
        if (runtime == null) {
            RecipePreviews.fail("JEI is still loading", null);
            return null;
        }
        IRecipeManager manager = runtime.getRecipeManager();
        if (byId == null) {
            index(manager);
        }
        Found found = byId.get(id);
        if (live != null) {
             
            IRecipeCategory<?> category = found != null && found.recipe() instanceof RecipeHolder<?> loaded
                && loaded.value().getSerializer() == live.value().getSerializer()
                ? found.category() : bySerializer.get(live.value().getSerializer());
            if (category != null && category.getRecipeType().getRecipeClass().isInstance(live)) {
                RecipePreview preview = layout(runtime, category, live);
                if (preview != null) {
                    return preview;
                }
            }
        }
        if (found == null) {
            RecipePreviews.fail("JEI has no category showing " + id + " (" + byId.size() + " recipes indexed in "
                + categoryCount + " categories)", null);
            return null;
        }
        return layout(runtime, found.category(), found.recipe());
    }

    private void index(IRecipeManager manager) {
        Map<Identifier, Found> ids = new HashMap<>();
        Map<RecipeSerializer<?>, IRecipeCategory<?>> serializers = new HashMap<>();
        List<IRecipeCategory<?>> categories = manager.createRecipeCategoryLookup().get().toList();
        for (IRecipeCategory<?> category : categories) {
            indexCategory(manager, category, ids, serializers);
        }
        categoryCount = categories.size();
        byId = ids;
        bySerializer = serializers;
    }

    private static <T> void indexCategory(IRecipeManager manager, IRecipeCategory<T> category, Map<Identifier, Found> ids,
                                          Map<RecipeSerializer<?>, IRecipeCategory<?>> serializers) {
        List<T> recipes;
        try {
            recipes = manager.createRecipeLookup(category.getRecipeType()).get().toList();
        } catch (RuntimeException e) {
            RecipePreviews.fail("JEI category " + category.getRecipeType().getUid() + " could not be listed: " + e, e);
            return;
        }
        for (T recipe : recipes) {
             
            try {
                Identifier id = category.getIdentifier(recipe);
                if (id != null) {
                    ids.putIfAbsent(id, new Found(category, recipe));
                }
                if (recipe instanceof RecipeHolder<?> holder) {
                    serializers.putIfAbsent(holder.value().getSerializer(), category);
                }
            } catch (RuntimeException ignored) {
                 
            }
        }
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private static <T> RecipePreview layout(IJeiRuntime runtime, IRecipeCategory<T> category, Object recipe) {
        try {
            IRecipeLayoutDrawable<T> layout = runtime.getRecipeManager()
                .createRecipeLayoutDrawable(category, (T) recipe, runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup())
                .orElse(null);
            if (layout == null) {
                RecipePreviews.fail("JEI category " + category.getRecipeType().getUid() + " refused the recipe", null);
                return null;
            }
            layout.setPosition(0, 0);
            return new JeiPreview(layout);
        } catch (RuntimeException e) {
            RecipePreviews.fail("JEI category " + category.getRecipeType().getUid() + " failed to lay out the recipe: " + e, e);
            return null;
        }
    }

     
    @Nullable
    static <T> String ingredientId(IJeiRuntime runtime, ITypedIngredient<T> typed) {
        try {
            Identifier id = runtime.getIngredientManager().getIngredientHelper(typed.getType()).getIdentifier(typed.getIngredient());
            return id != null ? id.toString() : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Nullable
    private static Rect2i slotBox(IRecipeSlotDrawable drawable) {
        Rect2i area = drawable.getAreaIncludingBackground();
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (int y = area.getY(); y < area.getY() + area.getHeight(); y++) {
            for (int x = area.getX(); x < area.getX() + area.getWidth(); x++) {
                if (drawable.isMouseOver(x + 0.5, y + 0.5)) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < minX) {
            return null;
        }
        return new Rect2i(minX - 1, minY - 1, maxX - minX + 3, maxY - minY + 3);
    }

    private record JeiPreview(IRecipeLayoutDrawable<?> layout) implements RecipePreview {

        @Override
        public int width() {
            return layout.getRect().getWidth();
        }

        @Override
        public int height() {
            return layout.getRect().getHeight();
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            layout.drawRecipe(graphics, mouseX, mouseY);
        }

        @Override
        public List<PreviewSlot> slots() {
            List<PreviewSlot> slots = new ArrayList<>();
            for (IRecipeSlotView view : layout.getRecipeSlotsView().getSlotViews()) {
                RecipeIngredientRole role = view.getRole();
                if ((role != RecipeIngredientRole.INPUT && role != RecipeIngredientRole.OUTPUT) || !(view instanceof IRecipeSlotDrawable drawable)) {
                    continue;
                }
                 
                Rect2i r = slotBox(drawable);
                if (r == null) {
                    continue;
                }
                List<ItemStack> items = new ArrayList<>();
                List<String> fluids = new ArrayList<>();
                List<String> others = new ArrayList<>();
                IJeiRuntime runtime = AxonJeiPlugin.runtime();
                for (ITypedIngredient<?> typed : view.getAllIngredientsList()) {
                    if (typed.getItemStack().isPresent()) {
                        items.add(typed.getItemStack().get());
                        continue;
                    }
                    String id = runtime != null ? ingredientId(runtime, typed) : null;
                    if (id == null) {
                        continue;
                    }
                    if (runtime.getJeiHelpers().getPlatformFluidHelper().getFluidIngredientType().equals(typed.getType())) {
                        fluids.add(id);
                    } else {
                        others.add(id);
                    }
                }
                slots.add(new PreviewSlot(role == RecipeIngredientRole.OUTPUT, items, fluids, others, r.getX(), r.getY(), r.getWidth(), r.getHeight()));
            }
            return slots;
        }
    }
}
