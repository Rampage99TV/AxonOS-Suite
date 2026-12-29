package it.axonos.items.client.viewer;

import it.axonos.items.DisabledItems;
import me.shedaniel.math.impl.PointHelper;
import me.shedaniel.rei.api.client.REIRuntime;
import me.shedaniel.rei.api.client.gui.screen.DisplayScreen;
import me.shedaniel.rei.api.client.overlay.ScreenOverlay;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.plugins.PluginManager;
import me.shedaniel.rei.api.common.registry.ReloadStage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;


public class ItemsReiPlugin implements REIClientPlugin {

    private static final int RELOAD_CHECK_MILLIS = 100;

    @Override
    public double getPriority() {
        return 1000;
    }

    @Override
    public void registerEntries(EntryRegistry registry) {
        registry.removeEntryIf(ItemsReiPlugin::isDisabled);
    }

    @Override
    public void postStage(PluginManager<REIClientPlugin> manager, ReloadStage stage) {
        if (stage == ReloadStage.END) {
            ItemViewers.add("REI", new ReiViewer());
            afterReload();
        }
    }

    private static void afterReload() {
        Minecraft minecraft = Minecraft.getInstance();
        CompletableFuture.delayedExecutor(RELOAD_CHECK_MILLIS, TimeUnit.MILLISECONDS, minecraft).execute(() -> {
            if (PluginManager.areAnyReloading()) {
                afterReload();
                return;
            }
            ItemViewers.refresh();
            if (minecraft.screen instanceof AbstractContainerScreen<?> screen) {
                screen.resize(minecraft, minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight());
            }
        });
    }

    private static final class ReiViewer implements ItemViewers.Viewer {

        @Override
        public ItemStack hovered(Screen screen) {
            ScreenOverlay overlay = REIRuntime.getInstance().getOverlay().orElse(null);
            if (overlay == null) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = itemOf(overlay.getEntryList().getFocusedStack());
            if (stack.isEmpty()) {
                stack = overlay.getFavoritesList().map(list -> itemOf(list.getFocusedStack())).orElse(ItemStack.EMPTY);
            }
            if (stack.isEmpty() && screen instanceof DisplayScreen) {
                stack = itemOf(ScreenRegistry.getInstance().getFocusedStack(screen, PointHelper.ofMouse()));
            }
            return stack;
        }

        @Override
        public void refresh() {
            if (DisabledItems.client().isEmpty() || PluginManager.areAnyReloading()) {
                return;
            }
            EntryRegistry registry = EntryRegistry.getInstance();
            if (registry.removeEntryIf(ItemsReiPlugin::isDisabled)) {
                REIRuntime.getInstance().getOverlay().ifPresent(ScreenOverlay::queueReloadSearch);
            }
        }
    }

    private static boolean isDisabled(EntryStack<?> entry) {
        return DisabledItems.contains(itemOf(entry));
    }

    private static ItemStack itemOf(@Nullable EntryStack<?> entry) {
        return entry != null && !entry.isEmpty() && entry.getValue() instanceof ItemStack stack ? stack : ItemStack.EMPTY;
    }
}
