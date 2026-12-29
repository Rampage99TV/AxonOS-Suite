package it.axonos.recipes.client.preview;

import it.axonos.recipes.AxonRecipesCommon;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.buttons.IButtonState;
import mezz.jei.api.gui.buttons.IIconButtonController;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.inputs.IJeiUserInput;
import mezz.jei.api.recipe.advanced.IRecipeButtonControllerFactory;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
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

import java.util.ArrayList;
import java.util.List;

 
@JeiPlugin
public final class AxonJeiPlugin implements IModPlugin {

    private static volatile IJeiRuntime runtime;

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
        registration.addRecipeButtonFactory(new PencilButtons());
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

     
    private static final IDrawable PENCIL_ICON = new IDrawable() {
        @Override
        public int getWidth() {
            return 8;
        }

        @Override
        public int getHeight() {
            return 8;
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, int x, int y) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(x, y);
            graphics.pose().scale(0.5F);
            graphics.item(new ItemStack(Items.WRITABLE_BOOK), 0, 0);
            graphics.pose().popMatrix();
        }
    };

    private static final class PencilButtons implements IRecipeButtonControllerFactory {

        @Override
        public <T> IIconButtonController createButtonController(IRecipeLayoutDrawable<T> layout) {
            return new PencilButton<>(layout);
        }
    }

    private static final class PencilButton<T> implements IIconButtonController {
        private final IRecipeLayoutDrawable<T> layout;

        PencilButton(IRecipeLayoutDrawable<T> layout) {
            this.layout = layout;
        }

        private EditTarget target() {
            return AxonJeiPlugin.target(layout.getRecipe(), layout.getRecipeCategory());
        }

        @Override
        public void initState(IButtonState state) {
            state.setIcon(PENCIL_ICON);
            updateState(state);
        }

        @Override
        public void updateState(IButtonState state) {
            boolean visible = canEdit();
            state.setVisible(visible);
            state.setActive(visible && target().editable());
        }

        @Override
        public void getTooltips(ITooltipBuilder tooltip) {
            EditTarget target = target();
            tooltip.addAll(ViewerEditScreen.pencilTooltip(target.id(), target.editable()));
        }

        @Override
        public boolean onPress(IJeiUserInput input) {
            EditTarget target = target();
            if (!canEdit() || !target.editable()) {
                return false;
            }
            if (!input.isSimulate()) {
                Minecraft.getInstance().execute(() -> ViewerEditScreen.open(target.id(), target.holder()));
            }
            return true;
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
