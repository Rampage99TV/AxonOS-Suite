package it.axonos.recipes.server;

import it.axonos.recipes.AxonRecipesCommon;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

 
public final class RecipeHotReloader {

    private static final AtomicBoolean RELOADING = new AtomicBoolean();

    private RecipeHotReloader() {
    }

    public static boolean isReloading() {
        return RELOADING.get();
    }

     
    public static boolean reload(MinecraftServer server, Consumer<@Nullable Throwable> onDone) {
        if (!RELOADING.compareAndSet(false, true)) {
            return false;
        }
        server.reloadResources(server.getPackRepository().getSelectedIds()).whenComplete((ignored, error) -> server.execute(() -> {
            RELOADING.set(false);
            if (error != null) {
                AxonRecipesCommon.LOGGER.warn("AxonOS Recipes hot-reload failed", error);
            }
            onDone.accept(error);
        }));
        return true;
    }
}
