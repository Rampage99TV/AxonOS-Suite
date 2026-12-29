package it.axonos.stages.client;

import it.axonos.stages.model.GeneratedRecipes;
import it.axonos.stages.model.StageDefinition;
import it.axonos.stages.server.ServerStages;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;


public final class ClientRecipes {

    @Nullable
    private static Collection<RecipeHolder<?>> source;
    private static List<RecipeHolder<?>> all = List.of();
    private static Supplier<Collection<RecipeHolder<?>>> syncedSource = List::of;
    private static final Map<Identifier, RecipeHolder<?>> BY_ID = new HashMap<>();
    private static final Map<Recipe<?>, RecipeHolder<?>> BY_VALUE = new IdentityHashMap<>();

    private ClientRecipes() {
    }

    public static void setSyncedSource(Supplier<Collection<RecipeHolder<?>>> source) {
        syncedSource = source;
    }

    public static void shareWithServer() {
        if (Minecraft.getInstance().hasSingleplayerServer()) {
            ServerStages.setClientCopy(syncedSource.get());
        }
    }

    public static List<RecipeHolder<?>> all() {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        Collection<RecipeHolder<?>> current = server != null ? server.getRecipeManager().getRecipes() : syncedSource.get();
        if (!sameRecipes(current, source)) {
            source = current;
            all = GeneratedRecipes.expand(current).recipes();
            BY_ID.clear();
            BY_VALUE.clear();
            for (RecipeHolder<?> recipe : all) {
                BY_ID.put(recipe.id().identifier(), recipe);
                BY_VALUE.put(recipe.value(), recipe);
            }
        }
        return all;
    }

    private static boolean sameRecipes(Collection<RecipeHolder<?>> current, @Nullable Collection<RecipeHolder<?>> previous) {
        if (current == previous) {
            return true;
        }
        return previous != null && !current.isEmpty() && current.size() == previous.size()
            && current.iterator().next() == previous.iterator().next();
    }

    public static Optional<RecipeHolder<?>> byId(Identifier id) {
        all();
        return Optional.ofNullable(BY_ID.get(id));
    }

    public static Optional<RecipeHolder<?>> find(@Nullable Object shown, @Nullable Identifier id) {
        all();
        Object value = shown instanceof RecipeHolder<?> holder ? holder.value() : shown;
        RecipeHolder<?> known = value == null ? null : BY_VALUE.get(value);
        if (known == null && id != null) {
            known = BY_ID.get(id);
            String path = id.getPath();
            for (int slash = path.indexOf('/'); known == null && slash >= 0; slash = path.indexOf('/', slash + 1)) {
                known = BY_ID.get(id.withPath(path.substring(slash + 1)));
            }
        }
        return Optional.ofNullable(known);
    }

    public static List<StageDefinition> stages(RecipeHolder<?> recipe, String machineMod) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? List.of()
            : ClientStages.index().recipe(recipe, minecraft.level.registryAccess(), machineMod);
    }
}
