package it.axonos.recipes.client.preview;

import it.axonos.recipes.AxonRecipesCommon;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.category.extensions.IRecipeCategoryDecorator;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.runtime.IRecipesGui;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

 
@JeiPlugin
public final class AxonJeiPlugin implements IModPlugin {

    private static final int PENCIL = 9;

    private static volatile IJeiRuntime runtime;
     
    private static boolean mouseWasDown;

    static IJeiRuntime runtime() {
        return runtime;
    }

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(AxonRecipesCommon.MOD_ID, "editor_preview");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        RecipePreviews.invalidate();
        ItemStack show = ViewerEditScreen.pendingShow;
        ViewerEditScreen.pendingShow = null;
        if (show != null && net.minecraft.util.Util.getMillis() - ViewerEditScreen.pendingShowAt < 15_000L) {
             
            Minecraft.getInstance().execute(() -> jeiRuntime.getRecipesGui().show(
                jeiRuntime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, show)));
        }
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        RecipePreviews.invalidate();
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        registration.getJeiHelpers().getAllRecipeTypes().forEach(type -> addPencil(registration, type));
    }

    private static <T> void addPencil(IAdvancedRegistration registration, mezz.jei.api.recipe.types.IRecipeType<T> type) {
        registration.addRecipeCategoryDecorator(type, new PencilDecorator<>());
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiScreenHandler(ViewerEditScreen.class, screen -> {
            Rect2i area = screen.guiArea();
            return new GuiProperties(area.getX(), area.getY(), area.getWidth(), area.getHeight(), screen.width, screen.height);
        });
        registration.addGhostIngredientHandler(ViewerEditScreen.class, new DropHandler());
    }

     

     
    private record EditTarget(@Nullable Identifier id, @Nullable RecipeHolder<?> holder, boolean editable) {
    }

     
    private static boolean canEdit() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.level != null && minecraft.player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
    }

     
    private static <T> EditTarget target(T recipe, IRecipeCategory<T> category) {
        Minecraft minecraft = Minecraft.getInstance();
        RecipeHolder<?> holder = recipe instanceof RecipeHolder<?> h ? h : null;
        Identifier id = null;
        try {
            id = category.getIdentifier(recipe);
        } catch (RuntimeException ignored) {
             
        }
        if (id == null && holder != null) {
            id = holder.id().identifier();
        }
        boolean loaded = id != null && minecraft.level != null && it.axonos.recipes.client.ClientRecipes.byId(id).isPresent();
        return new EditTarget(id, holder, id != null && (loaded || holder != null));
    }

     
    private static final int BUTTON = 13;

     
    private static int pencilX(IRecipeCategory<?> category) {
        return category.getHeight() >= 39 ? category.getWidth() + 6 : category.getWidth() + 6 + BUTTON + 2;
    }

    private static int pencilY(IRecipeCategory<?> category) {
        return category.getHeight() >= 39 ? category.getHeight() - 39 : category.getHeight() - 9;
    }

    private static boolean overPencil(IRecipeCategory<?> category, double mouseX, double mouseY) {
        int x = pencilX(category);
        int y = pencilY(category);
        return mouseX >= x && mouseX < x + BUTTON && mouseY >= y && mouseY < y + BUTTON;
    }

     
    private static final class PencilDecorator<T> implements IRecipeCategoryDecorator<T> {

        @Override
        public void draw(T recipe, IRecipeCategory<T> category, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
             
            if (!canEdit() || !(Minecraft.getInstance().gui.screen() instanceof IRecipesGui)) {
                return;
            }
            boolean hovered = overPencil(category, mouseX, mouseY);
            EditTarget target = hovered ? target(recipe, category) : null;
            ViewerEditScreen.drawPencilButton(graphics, pencilX(category), pencilY(category), BUTTON, hovered, target == null || target.editable());
            Minecraft minecraft = Minecraft.getInstance();
            if (!hovered && !mouseWasDown) {
                return;
            }
            boolean down = GLFW.glfwGetMouseButton(minecraft.getWindow().handle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            if (hovered) {
                if (down && !mouseWasDown && target.editable()) {
                     
                    minecraft.execute(() -> ViewerEditScreen.open(target.id(), target.holder()));
                }
                mouseWasDown = down;
                 
                List<Component> lines = ViewerEditScreen.pencilTooltip(target.id(), target.editable());
                graphics.nextStratum();
                graphics.pose().pushMatrix();
                graphics.setComponentTooltipForNextFrame(minecraft.font, lines, (int) mouseX, (int) mouseY);
                graphics.pose().popMatrix();
            } else if (!down) {
                mouseWasDown = false;
            }
        }
    }

     

    private record GuiProperties(int guiLeft, int guiTop, int guiXSize, int guiYSize, int screenWidth, int screenHeight)
        implements IGuiProperties {

        @Override
        public Class<? extends Screen> screenClass() {
            return ViewerEditScreen.class;
        }
    }

     
    private static final class DropHandler implements IGhostIngredientHandler<ViewerEditScreen> {

        @Override
        public <I> List<Target<I>> getTargetsTyped(ViewerEditScreen screen, ITypedIngredient<I> ingredient, boolean doStart) {
            List<Target<I>> targets = new ArrayList<>();
            JsonSlotMapper.Kind kind;
            String id;
            if (ingredient.getItemStack().isPresent()) {
                kind = JsonSlotMapper.Kind.ITEM;
                id = BuiltInRegistries.ITEM.getKey(ingredient.getItemStack().get().getItem()).toString();
            } else {
                IJeiRuntime jei = runtime;
                if (jei == null) {
                    return targets;
                }
                id = JeiPreviewProvider.ingredientId(jei, ingredient);
                boolean fluid = ingredient.getType().equals(jei.getJeiHelpers().getPlatformFluidHelper().getFluidIngredientType());
                kind = fluid ? JsonSlotMapper.Kind.FLUID : JsonSlotMapper.Kind.OTHER;
            }
            if (id == null || id.isEmpty()) {
                return targets;
            }
            for (ViewerEditScreen.DropTarget drop : screen.dropTargets(kind)) {
                targets.add(new Target<>() {
                    @Override
                    public Rect2i getArea() {
                        return drop.area();
                    }

                    @Override
                    public void accept(I value) {
                        screen.drop(drop, kind, id);
                    }
                });
            }
            return targets;
        }

        @Override
        public void onComplete() {
        }
    }
}
